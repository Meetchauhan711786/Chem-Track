package com.rpindustries.chemtrack.service;

import com.rpindustries.chemtrack.dto.AuditVerifyResultDto;
import com.rpindustries.chemtrack.entity.AuditAction;
import com.rpindustries.chemtrack.entity.AuditLog;
import com.rpindustries.chemtrack.repository.AuditLogRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.support.TransactionTemplate;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.HexFormat;
import java.util.List;

@Service
public class AuditService {

    private static final String GENESIS_HASH = "GENESIS";
    private static final DateTimeFormatter HASH_TS_FMT = DateTimeFormatter.ISO_LOCAL_DATE_TIME;

    private final AuditLogRepository auditLogRepository;
    private final TransactionTemplate requiresNewTx;

    public AuditService(AuditLogRepository auditLogRepository) {
        this(auditLogRepository, null);
    }

    @Autowired
    public AuditService(AuditLogRepository auditLogRepository, PlatformTransactionManager transactionManager) {
        this.auditLogRepository = auditLogRepository;
        if (transactionManager != null) {
            TransactionTemplate template = new TransactionTemplate(transactionManager);
            template.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);
            this.requiresNewTx = template;
        } else {
            this.requiresNewTx = null;
        }
    }

    public void log(AuditAction action, String entityType, String entityId, String details) {
        String username = "SYSTEM";
        String role = "SYSTEM";
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth != null && auth.isAuthenticated() && !"anonymousUser".equals(auth.getPrincipal())) {
            username = auth.getName();
            role = auth.getAuthorities().stream()
                    .findFirst()
                    .map(a -> a.getAuthority().replace("ROLE_", ""))
                    .orElse("USER");
        }
        appendChainedLog(username, role, action, entityType, entityId, details);
    }

    public void logExplicit(String username, String role, AuditAction action,
                            String entityType, String entityId, String details) {
        appendChainedLog(username, role, action, entityType, entityId, details);
    }

    public synchronized AuditLog appendChainedLog(String actorUsername, String actorRole, AuditAction action,
                                                String entityType, String entityId, String details) {
        if (requiresNewTx != null) {
            return requiresNewTx.execute(status -> doAppendChainedLog(actorUsername, actorRole, action, entityType, entityId, details));
        }
        return doAppendChainedLog(actorUsername, actorRole, action, entityType, entityId, details);
    }

    private AuditLog doAppendChainedLog(String actorUsername, String actorRole, AuditAction action,
                                        String entityType, String entityId, String details) {
        String previousHash = auditLogRepository.findTopByOrderByIdDesc()
                .map(AuditLog::getEntryHash)
                .orElse(GENESIS_HASH);

        LocalDateTime nowSec = LocalDateTime.now().truncatedTo(ChronoUnit.SECONDS);
        String cleanDetails = details != null && details.length() > 495 ? details.substring(0, 495) : details;
        String entryHash = computeEntryHash(previousHash, actorUsername, actorRole, action,
                entityType, entityId, cleanDetails, nowSec);

        AuditLog entry = new AuditLog(actorUsername, actorRole, action, entityType, entityId,
                cleanDetails, previousHash, entryHash, nowSec);
        return auditLogRepository.save(entry);
    }

    public Page<AuditLog> search(String actor, AuditAction action, String entityType,
                                 LocalDateTime fromDt, LocalDateTime toDt, Pageable pageable) {
        String cleanActor = (actor != null && !actor.isBlank()) ? actor.trim() : null;
        String cleanEntity = (entityType != null && !entityType.isBlank()) ? entityType.trim() : null;
        return auditLogRepository.searchLogs(cleanActor, action, cleanEntity, fromDt, toDt, pageable);
    }

    public List<AuditLog> searchForExport(String actor, AuditAction action, String entityType,
                                          LocalDateTime fromDt, LocalDateTime toDt) {
        String cleanActor = (actor != null && !actor.isBlank()) ? actor.trim() : null;
        String cleanEntity = (entityType != null && !entityType.isBlank()) ? entityType.trim() : null;
        return auditLogRepository.searchLogsAll(cleanActor, action, cleanEntity, fromDt, toDt);
    }

    public AuditVerifyResultDto verifyHashChain() {
        List<AuditLog> entries = auditLogRepository.findAllByOrderByIdAsc();
        if (entries.isEmpty()) {
            return new AuditVerifyResultDto(true, 0, 0, null, "Audit log is empty; hash chain is intact.");
        }

        String expectedPrev = GENESIS_HASH;
        long verified = 0;

        for (AuditLog entry : entries) {
            if (!expectedPrev.equals(entry.getPreviousHash())) {
                return new AuditVerifyResultDto(false, entries.size(), verified, entry.getId(),
                        "Chain break detected at audit log ID " + entry.getId() + ": previousHash mismatch.");
            }
            String recomputed = computeEntryHash(
                    entry.getPreviousHash(),
                    entry.getActorUsername(),
                    entry.getActorRole(),
                    entry.getAction(),
                    entry.getEntityType(),
                    entry.getEntityId(),
                    entry.getDetails(),
                    entry.getCreatedAt().truncatedTo(ChronoUnit.SECONDS)
            );
            if (!recomputed.equals(entry.getEntryHash())) {
                return new AuditVerifyResultDto(false, entries.size(), verified, entry.getId(),
                        "Tampering detected at audit log ID " + entry.getId() + ": SHA-256 digest mismatch.");
            }
            expectedPrev = entry.getEntryHash();
            verified++;
        }

        return new AuditVerifyResultDto(true, entries.size(), verified, null,
                "All " + verified + " audit records verified. Zero tampering detected.");
    }

    private String computeEntryHash(String previousHash, String actor, String role, AuditAction action,
                                    String entityType, String entityId, String details, LocalDateTime ts) {
        String payload = String.join("|",
                nullSafe(previousHash),
                nullSafe(actor),
                nullSafe(role),
                action != null ? action.name() : "",
                nullSafe(entityType),
                nullSafe(entityId),
                nullSafe(details),
                ts != null ? ts.format(HASH_TS_FMT) : ""
        );
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] bytes = digest.digest(payload.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(bytes);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 unavailable", e);
        }
    }

    private String nullSafe(String s) {
        return s == null ? "" : s;
    }
}

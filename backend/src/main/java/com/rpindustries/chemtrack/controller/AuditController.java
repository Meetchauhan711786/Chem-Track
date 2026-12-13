package com.rpindustries.chemtrack.controller;

import com.rpindustries.chemtrack.dto.AuditVerifyResultDto;
import com.rpindustries.chemtrack.entity.AuditAction;
import com.rpindustries.chemtrack.entity.AuditLog;
import com.rpindustries.chemtrack.service.AuditService;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;

@RestController
@RequestMapping("/api/v1/audit")
@PreAuthorize("hasAnyRole('ADMIN', 'MANAGER')")
public class AuditController {

    private final AuditService auditService;

    public AuditController(AuditService auditService) {
        this.auditService = auditService;
    }

    @GetMapping
    public ResponseEntity<Page<AuditLog>> searchAuditLogs(
            @RequestParam(required = false) String actor,
            @RequestParam(required = false) AuditAction action,
            @RequestParam(required = false) String entityType,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fromDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate toDate,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "25") int size) {
        LocalDateTime fromDt = fromDate != null ? fromDate.atStartOfDay() : null;
        LocalDateTime toDt = toDate != null ? toDate.atTime(LocalTime.MAX) : null;
        return ResponseEntity.ok(auditService.search(actor, action, entityType, fromDt, toDt, PageRequest.of(page, size)));
    }

    @GetMapping("/verify")
    public ResponseEntity<AuditVerifyResultDto> verifyChain() {
        return ResponseEntity.ok(auditService.verifyHashChain());
    }

    @GetMapping("/export")
    public ResponseEntity<byte[]> exportCsv(
            @RequestParam(required = false) String actor,
            @RequestParam(required = false) AuditAction action,
            @RequestParam(required = false) String entityType,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fromDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate toDate) {
        LocalDateTime fromDt = fromDate != null ? fromDate.atStartOfDay() : null;
        LocalDateTime toDt = toDate != null ? toDate.atTime(LocalTime.MAX) : null;

        List<AuditLog> logs = auditService.searchForExport(actor, action, entityType, fromDt, toDt);
        StringBuilder sb = new StringBuilder("ID,Timestamp,Actor,Role,Action,EntityType,EntityId,Details,PreviousHash,EntryHash\n");
        for (AuditLog log : logs) {
            sb.append(log.getId()).append(',')
                    .append(csvEscape(log.getCreatedAt().toString())).append(',')
                    .append(csvEscape(log.getActorUsername())).append(',')
                    .append(csvEscape(log.getActorRole())).append(',')
                    .append(csvEscape(log.getAction().name())).append(',')
                    .append(csvEscape(log.getEntityType())).append(',')
                    .append(csvEscape(log.getEntityId())).append(',')
                    .append(csvEscape(log.getDetails())).append(',')
                    .append(csvEscape(log.getPreviousHash())).append(',')
                    .append(csvEscape(log.getEntryHash())).append('\n');
        }

        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"chem-track-audit-trail.csv\"")
                .contentType(MediaType.parseMediaType("text/csv"))
                .body(sb.toString().getBytes(StandardCharsets.UTF_8));
    }

    private String csvEscape(String val) {
        if (val == null) return "\"\"";
        return "\"" + val.replace("\"", "\"\"") + "\"";
    }
}

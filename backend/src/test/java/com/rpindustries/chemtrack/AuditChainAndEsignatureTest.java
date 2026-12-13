package com.rpindustries.chemtrack;

import com.rpindustries.chemtrack.dto.AuditVerifyResultDto;
import com.rpindustries.chemtrack.dto.QcManagerDecisionRequest;
import com.rpindustries.chemtrack.entity.*;
import com.rpindustries.chemtrack.repository.*;
import com.rpindustries.chemtrack.service.AuditService;
import com.rpindustries.chemtrack.service.QcInspectionService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AuditChainAndEsignatureTest {

    @Mock private AuditLogRepository auditLogRepository;
    @Mock private QcInspectionRepository qcRepo;
    @Mock private ProductionBatchRepository batchRepo;
    @Mock private ProductRepository productRepo;
    @Mock private UserAccountRepository userRepo;

    @Test
    void auditChainDetectsModifiedRecordHashMismatch() {
        AuditService service = new AuditService(auditLogRepository);
        LocalDateTime ts = LocalDateTime.now().truncatedTo(ChronoUnit.SECONDS);

        AuditLog log = new AuditLog("admin", "ADMIN", AuditAction.CREATE_CHEMICAL,
                "Chemical", "CHM-001", "Original details", "GENESIS", "deadbeef_invalid_hash", ts);
        ReflectionTestUtils.setField(log, "id", 1L);

        when(auditLogRepository.findAllByOrderByIdAsc()).thenReturn(List.of(log));

        AuditVerifyResultDto verify = service.verifyHashChain();
        assertFalse(verify.isValid());
        assertEquals(1L, verify.getFirstBrokenId());
        assertTrue(verify.getMessage().contains("Tampering detected"));
    }

    @Test
    void eSignatureRequiresMatchingManagerPasswordAndOosJustification() {
        BCryptPasswordEncoder encoder = new BCryptPasswordEncoder();
        AuditService audit = new AuditService(auditLogRepository);
        QcInspectionService qcService = new QcInspectionService(
                qcRepo, batchRepo, productRepo, userRepo, encoder, audit);

        UserAccount manager = new UserAccount();
        manager.setUsername("mgr1");
        manager.setFullName("Rajesh Sharma");
        manager.setPasswordHash(encoder.encode("CorrectPass#123"));

        QcInspection qc = new QcInspection();
        qc.setId(5L);
        qc.setBatchId("BCH-5");
        qc.setStatus(QcStatus.SUBMITTED_TO_MANAGER);
        qc.setOutOfSpec(true);
        qc.setOutOfSpecDetails("Purity below min");

        when(userRepo.findByUsername("mgr1")).thenReturn(Optional.of(manager));
        when(qcRepo.findById(5L)).thenReturn(Optional.of(qc));
        when(qcRepo.save(any())).thenAnswer(inv -> inv.getArgument(0));

        QcManagerDecisionRequest badSig = new QcManagerDecisionRequest();
        badSig.setDecision(QcStatus.PASSED);
        badSig.setSignaturePassword("WrongPass");
        assertThrows(IllegalArgumentException.class, () -> qcService.managerVerifyDecision(5L, badSig, "mgr1"));

        QcManagerDecisionRequest missingJust = new QcManagerDecisionRequest();
        missingJust.setDecision(QcStatus.PASSED);
        missingJust.setSignaturePassword("CorrectPass#123");
        assertThrows(IllegalArgumentException.class, () -> qcService.managerVerifyDecision(5L, missingJust, "mgr1"));

        missingJust.setOutOfSpecJustification("Verified secondary HPLC run passed");
        QcInspection signed = qcService.managerVerifyDecision(5L, missingJust, "mgr1");
        assertEquals(QcStatus.PASSED, signed.getStatus());
        assertEquals("Rajesh Sharma", signed.getSignedByFullName());
    }
}

package com.rpindustries.chemtrack.service;

import com.rpindustries.chemtrack.dto.AdminMasterDtos;
import com.rpindustries.chemtrack.dto.QcManagerDecisionRequest;
import com.rpindustries.chemtrack.dto.QcSubmissionRequest;
import com.rpindustries.chemtrack.entity.*;
import com.rpindustries.chemtrack.exception.ResourceNotFoundException;
import com.rpindustries.chemtrack.repository.ProductRepository;
import com.rpindustries.chemtrack.repository.ProductionBatchRepository;
import com.rpindustries.chemtrack.repository.QcInspectionRepository;
import com.rpindustries.chemtrack.repository.UserAccountRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Service
public class QcInspectionService {

    private final QcInspectionRepository qcRepository;
    private final ProductionBatchRepository batchRepository;
    private final ProductRepository productRepository;
    private final UserAccountRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuditService auditService;

    public QcInspectionService(QcInspectionRepository qcRepository,
                               ProductionBatchRepository batchRepository,
                               ProductRepository productRepository,
                               UserAccountRepository userRepository,
                               PasswordEncoder passwordEncoder,
                               AuditService auditService) {
        this.qcRepository = qcRepository;
        this.batchRepository = batchRepository;
        this.productRepository = productRepository;
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.auditService = auditService;
    }

    public List<QcInspection> getAllInspections() {
        return qcRepository.findAll();
    }

    @Transactional
    public QcInspection createInspection(AdminMasterDtos.CreateQcRequest req) {
        QcInspection inspection = new QcInspection();
        inspection.setBatchId(req.getBatchId().trim());
        inspection.setChemicalName(req.getChemicalName().trim());
        inspection.setTestProtocol(req.getTestProtocol().trim());
        inspection.setScheduledDate(req.getScheduledDate().trim());
        inspection.setStatus(QcStatus.PENDING_SAMPLING);

        QcInspection saved = qcRepository.save(inspection);
        auditService.log(AuditAction.CREATE_QC_INSPECTION, "QcInspection", saved.getBatchId(),
                "Scheduled QC protocol: " + saved.getTestProtocol());
        return saved;
    }

    @Transactional
    public QcInspection submitTestResults(Long id, QcSubmissionRequest req, String username, Role role) {
        QcInspection qc = qcRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("QC Inspection not found: " + id));

        if (qc.getStatus() == QcStatus.PASSED || qc.getStatus() == QcStatus.FAILED) {
            throw new IllegalStateException("QC record is locked after Manager verification (" + qc.getStatus() + ").");
        }

        qc.setPurityPercent(req.getPurityPercent());
        qc.setMoisturePercent(req.getMoisturePercent());
        qc.setPhLevel(req.getPhLevel());
        qc.setAppearanceResult(req.getAppearanceResult().trim());
        qc.setTestRemarks(req.getTestRemarks() != null ? req.getTestRemarks().trim() : null);
        qc.setTestedByUsername(username);
        qc.setTestedByRole(role);
        qc.setSubmittedAt(LocalDateTime.now());
        qc.setStatus(QcStatus.SUBMITTED_TO_MANAGER);

        evaluateAgainstProductSpecs(qc, req);

        QcInspection saved = qcRepository.save(qc);

        batchRepository.findByBatchId(qc.getBatchId()).ifPresent(batch -> {
            batch.setQcStatus(BatchStatus.PENDING_MANAGER_REVIEW);
            batchRepository.save(batch);
        });

        auditService.log(AuditAction.SUBMIT_QC_RESULTS, "QcInspection", qc.getBatchId(),
                "Submitted QC readings (Purity: " + req.getPurityPercent() + "%, pH: " + req.getPhLevel()
                        + (Boolean.TRUE.equals(saved.getOutOfSpec()) ? ", OUT-OF-SPEC FLAGGED" : "") + ")");

        return saved;
    }

    private void evaluateAgainstProductSpecs(QcInspection qc, QcSubmissionRequest req) {
        Product product = batchRepository.findByBatchId(qc.getBatchId())
                .flatMap(b -> b.getProductId() != null
                        ? productRepository.findById(b.getProductId())
                        : productRepository.findByNameIgnoreCase(qc.getChemicalName()))
                .orElse(productRepository.findByNameIgnoreCase(qc.getChemicalName()).orElse(null));

        if (product == null) {
            qc.setOutOfSpec(false);
            qc.setOutOfSpecDetails(null);
            return;
        }

        List<String> flags = new ArrayList<>();
        if (req.getPurityPercent().compareTo(product.getPurityMin()) < 0
                || req.getPurityPercent().compareTo(product.getPurityMax()) > 0) {
            flags.add("Purity " + req.getPurityPercent() + "% outside [" + product.getPurityMin() + "-" + product.getPurityMax() + "%]");
        }
        if (req.getMoisturePercent().compareTo(product.getMoistureMin()) < 0
                || req.getMoisturePercent().compareTo(product.getMoistureMax()) > 0) {
            flags.add("Moisture " + req.getMoisturePercent() + "% outside [" + product.getMoistureMin() + "-" + product.getMoistureMax() + "%]");
        }
        if (req.getPhLevel().compareTo(product.getPhMin()) < 0
                || req.getPhLevel().compareTo(product.getPhMax()) > 0) {
            flags.add("pH " + req.getPhLevel() + " outside [" + product.getPhMin() + "-" + product.getPhMax() + "]");
        }

        if (flags.isEmpty()) {
            qc.setOutOfSpec(false);
            qc.setOutOfSpecDetails(null);
        } else {
            qc.setOutOfSpec(true);
            qc.setOutOfSpecDetails(String.join("; ", flags));
        }
    }

    @Transactional
    public QcInspection managerVerifyDecision(Long id, QcManagerDecisionRequest req, String managerUsername) {
        UserAccount manager = userRepository.findByUsername(managerUsername)
                .orElseThrow(() -> new ResourceNotFoundException("Manager not found: " + managerUsername));

        if (!passwordEncoder.matches(req.getSignaturePassword(), manager.getPasswordHash())) {
            throw new IllegalArgumentException("Electronic signature failed: invalid password.");
        }

        QcInspection qc = qcRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("QC Inspection not found: " + id));

        if (qc.getStatus() == QcStatus.PASSED || qc.getStatus() == QcStatus.FAILED) {
            throw new IllegalStateException("QC inspection has already been electronically signed and locked.");
        }

        QcStatus decision = req.getDecision();
        if (decision != QcStatus.PASSED && decision != QcStatus.FAILED) {
            throw new IllegalArgumentException("Decision must be PASSED or FAILED.");
        }

        if (decision == QcStatus.FAILED && (req.getFailureReason() == null || req.getFailureReason().isBlank())) {
            throw new IllegalArgumentException("Failure reason is mandatory when rejecting/failing a batch.");
        }

        if (decision == QcStatus.PASSED && Boolean.TRUE.equals(qc.getOutOfSpec())
                && (req.getOutOfSpecJustification() == null || req.getOutOfSpecJustification().isBlank())) {
            throw new IllegalArgumentException(
                    "Written out-of-spec justification is mandatory to PASS a batch flagged outside product specifications.");
        }

        LocalDateTime now = LocalDateTime.now();
        String meaning = (req.getSignatureMeaning() != null && !req.getSignatureMeaning().isBlank())
                ? req.getSignatureMeaning().trim()
                : (decision == QcStatus.PASSED ? "Approved for Commercial Release" : "Rejected and Quarantined");

        qc.setStatus(decision);
        qc.setReviewedByManager(managerUsername);
        qc.setSignedByFullName(manager.getFullName());
        qc.setSignatureMeaning(meaning);
        qc.setSignedAt(now);
        qc.setManagerRemarks(req.getManagerRemarks() != null ? req.getManagerRemarks().trim() : null);
        qc.setOutOfSpecJustification(req.getOutOfSpecJustification() != null ? req.getOutOfSpecJustification().trim() : null);
        qc.setFailureReason(decision == QcStatus.FAILED ? req.getFailureReason().trim() : null);
        qc.setReviewedAt(now);
        QcInspection saved = qcRepository.save(qc);

        batchRepository.findByBatchId(qc.getBatchId()).ifPresent(batch -> {
            if (decision == QcStatus.PASSED) {
                batch.setQcStatus(BatchStatus.APPROVED);
                batch.setApprovedByManager(managerUsername);
                batch.setApprovalNotes(req.getManagerRemarks());
                batch.setFailureReason(null);
            } else {
                batch.setQcStatus(BatchStatus.REJECTED);
                batch.setApprovedByManager(managerUsername);
                batch.setFailureReason(req.getFailureReason().trim());
                batch.setApprovalNotes(req.getManagerRemarks());
            }
            batchRepository.save(batch);
        });

        AuditAction action = decision == QcStatus.PASSED ? AuditAction.MANAGER_QC_PASSED : AuditAction.MANAGER_QC_FAILED;
        auditService.log(action, "QcInspection", qc.getBatchId(),
                "E-Signed by " + manager.getFullName() + " [" + meaning + "] -> " + decision);

        return saved;
    }
}

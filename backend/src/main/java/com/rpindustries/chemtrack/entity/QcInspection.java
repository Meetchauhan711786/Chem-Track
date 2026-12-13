package com.rpindustries.chemtrack.entity;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "qc_inspections")
public class QcInspection {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "batch_id", nullable = false, length = 40)
    private String batchId;

    @Column(name = "chemical_name", nullable = false, length = 150)
    private String chemicalName;

    @Column(name = "test_protocol", nullable = false, length = 200)
    private String testProtocol;

    @Column(name = "scheduled_date", nullable = false, length = 40)
    private String scheduledDate;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, columnDefinition = "VARCHAR(40)")
    private QcStatus status = QcStatus.PENDING_SAMPLING;

    @Column(name = "purity_percent", precision = 6, scale = 2)
    private BigDecimal purityPercent;

    @Column(name = "moisture_percent", precision = 6, scale = 2)
    private BigDecimal moisturePercent;

    @Column(name = "ph_level", precision = 5, scale = 2)
    private BigDecimal phLevel;

    @Column(name = "appearance_result", length = 120)
    private String appearanceResult;

    @Column(name = "out_of_spec", nullable = false)
    private Boolean outOfSpec = false;

    @Column(name = "out_of_spec_details", length = 400)
    private String outOfSpecDetails;

    @Column(name = "out_of_spec_justification", length = 400)
    private String outOfSpecJustification;

    @Column(name = "test_remarks", length = 400)
    private String testRemarks;

    @Column(name = "tested_by_username", length = 60)
    private String testedByUsername;

    @Enumerated(EnumType.STRING)
    @Column(name = "tested_by_role", columnDefinition = "VARCHAR(30)")
    private Role testedByRole;

    @Column(name = "submitted_at")
    private LocalDateTime submittedAt;

    @Column(name = "reviewed_by_manager", length = 60)
    private String reviewedByManager;

    @Column(name = "signed_by_full_name", length = 120)
    private String signedByFullName;

    @Column(name = "signature_meaning", length = 120)
    private String signatureMeaning;

    @Column(name = "signed_at")
    private LocalDateTime signedAt;

    @Column(name = "failure_reason", length = 400)
    private String failureReason;

    @Column(name = "manager_remarks", length = 400)
    private String managerRemarks;

    @Column(name = "reviewed_at")
    private LocalDateTime reviewedAt;

    @Version
    @Column(nullable = false)
    private Long version = 0L;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getBatchId() { return batchId; }
    public void setBatchId(String batchId) { this.batchId = batchId; }

    public String getChemicalName() { return chemicalName; }
    public void setChemicalName(String chemicalName) { this.chemicalName = chemicalName; }

    public String getTestProtocol() { return testProtocol; }
    public void setTestProtocol(String testProtocol) { this.testProtocol = testProtocol; }

    public String getScheduledDate() { return scheduledDate; }
    public void setScheduledDate(String scheduledDate) { this.scheduledDate = scheduledDate; }

    public QcStatus getStatus() { return status; }
    public void setStatus(QcStatus status) { this.status = status; }

    public BigDecimal getPurityPercent() { return purityPercent; }
    public void setPurityPercent(BigDecimal purityPercent) { this.purityPercent = purityPercent; }

    public BigDecimal getMoisturePercent() { return moisturePercent; }
    public void setMoisturePercent(BigDecimal moisturePercent) { this.moisturePercent = moisturePercent; }

    public BigDecimal getPhLevel() { return phLevel; }
    public void setPhLevel(BigDecimal phLevel) { this.phLevel = phLevel; }

    public String getAppearanceResult() { return appearanceResult; }
    public void setAppearanceResult(String appearanceResult) { this.appearanceResult = appearanceResult; }

    public Boolean getOutOfSpec() { return outOfSpec; }
    public void setOutOfSpec(Boolean outOfSpec) { this.outOfSpec = outOfSpec; }

    public String getOutOfSpecDetails() { return outOfSpecDetails; }
    public void setOutOfSpecDetails(String outOfSpecDetails) { this.outOfSpecDetails = outOfSpecDetails; }

    public String getOutOfSpecJustification() { return outOfSpecJustification; }
    public void setOutOfSpecJustification(String outOfSpecJustification) { this.outOfSpecJustification = outOfSpecJustification; }

    public String getTestRemarks() { return testRemarks; }
    public void setTestRemarks(String testRemarks) { this.testRemarks = testRemarks; }

    public String getTestedByUsername() { return testedByUsername; }
    public void setTestedByUsername(String testedByUsername) { this.testedByUsername = testedByUsername; }

    public Role getTestedByRole() { return testedByRole; }
    public void setTestedByRole(Role testedByRole) { this.testedByRole = testedByRole; }

    public LocalDateTime getSubmittedAt() { return submittedAt; }
    public void setSubmittedAt(LocalDateTime submittedAt) { this.submittedAt = submittedAt; }

    public String getReviewedByManager() { return reviewedByManager; }
    public void setReviewedByManager(String reviewedByManager) { this.reviewedByManager = reviewedByManager; }

    public String getSignedByFullName() { return signedByFullName; }
    public void setSignedByFullName(String signedByFullName) { this.signedByFullName = signedByFullName; }

    public String getSignatureMeaning() { return signatureMeaning; }
    public void setSignatureMeaning(String signatureMeaning) { this.signatureMeaning = signatureMeaning; }

    public LocalDateTime getSignedAt() { return signedAt; }
    public void setSignedAt(LocalDateTime signedAt) { this.signedAt = signedAt; }

    public String getFailureReason() { return failureReason; }
    public void setFailureReason(String failureReason) { this.failureReason = failureReason; }

    public String getManagerRemarks() { return managerRemarks; }
    public void setManagerRemarks(String managerRemarks) { this.managerRemarks = managerRemarks; }

    public LocalDateTime getReviewedAt() { return reviewedAt; }
    public void setReviewedAt(LocalDateTime reviewedAt) { this.reviewedAt = reviewedAt; }

    public Long getVersion() { return version; }
    public void setVersion(Long version) { this.version = version; }
}

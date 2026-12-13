package com.rpindustries.chemtrack.dto;

import com.rpindustries.chemtrack.entity.QcStatus;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public class QcManagerDecisionRequest {
    @NotNull(message = "decision is required (PASSED or FAILED)")
    private QcStatus decision;

    @NotBlank(message = "Electronic signature requires re-entering your password")
    private String signaturePassword;

    private String signatureMeaning;
    private String outOfSpecJustification;
    private String failureReason;
    private String managerRemarks;

    public QcStatus getDecision() { return decision; }
    public void setDecision(QcStatus decision) { this.decision = decision; }

    public String getSignaturePassword() { return signaturePassword; }
    public void setSignaturePassword(String signaturePassword) { this.signaturePassword = signaturePassword; }

    public String getSignatureMeaning() { return signatureMeaning; }
    public void setSignatureMeaning(String signatureMeaning) { this.signatureMeaning = signatureMeaning; }

    public String getOutOfSpecJustification() { return outOfSpecJustification; }
    public void setOutOfSpecJustification(String outOfSpecJustification) { this.outOfSpecJustification = outOfSpecJustification; }

    public String getFailureReason() { return failureReason; }
    public void setFailureReason(String failureReason) { this.failureReason = failureReason; }

    public String getManagerRemarks() { return managerRemarks; }
    public void setManagerRemarks(String managerRemarks) { this.managerRemarks = managerRemarks; }
}

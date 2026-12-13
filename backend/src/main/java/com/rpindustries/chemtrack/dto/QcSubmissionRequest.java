package com.rpindustries.chemtrack.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;

public class QcSubmissionRequest {
    @NotNull(message = "purityPercent is required")
    private BigDecimal purityPercent;

    @NotNull(message = "moisturePercent is required")
    private BigDecimal moisturePercent;

    @NotNull(message = "phLevel is required")
    private BigDecimal phLevel;

    @NotBlank(message = "appearanceResult is required")
    private String appearanceResult;

    private String testRemarks;

    public BigDecimal getPurityPercent() { return purityPercent; }
    public void setPurityPercent(BigDecimal purityPercent) { this.purityPercent = purityPercent; }

    public BigDecimal getMoisturePercent() { return moisturePercent; }
    public void setMoisturePercent(BigDecimal moisturePercent) { this.moisturePercent = moisturePercent; }

    public BigDecimal getPhLevel() { return phLevel; }
    public void setPhLevel(BigDecimal phLevel) { this.phLevel = phLevel; }

    public String getAppearanceResult() { return appearanceResult; }
    public void setAppearanceResult(String appearanceResult) { this.appearanceResult = appearanceResult; }

    public String getTestRemarks() { return testRemarks; }
    public void setTestRemarks(String testRemarks) { this.testRemarks = testRemarks; }
}

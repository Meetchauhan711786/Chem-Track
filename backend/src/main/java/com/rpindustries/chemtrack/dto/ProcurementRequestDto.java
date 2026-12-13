package com.rpindustries.chemtrack.dto;

import com.rpindustries.chemtrack.entity.UrgencyLevel;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;

public class ProcurementRequestDto {
    @NotBlank(message = "chemicalId is required")
    private String chemicalId;

    @NotNull(message = "requestedVolume is required")
    @DecimalMin(value = "0.001", message = "requestedVolume must be greater than zero")
    private BigDecimal requestedVolume;

    @NotBlank(message = "Reason for purchase request is required")
    private String reason;

    private UrgencyLevel urgency = UrgencyLevel.NORMAL;

    public String getChemicalId() { return chemicalId; }
    public void setChemicalId(String chemicalId) { this.chemicalId = chemicalId; }

    public BigDecimal getRequestedVolume() { return requestedVolume; }
    public void setRequestedVolume(BigDecimal requestedVolume) { this.requestedVolume = requestedVolume; }

    public String getReason() { return reason; }
    public void setReason(String reason) { this.reason = reason; }

    public UrgencyLevel getUrgency() { return urgency; }
    public void setUrgency(UrgencyLevel urgency) { this.urgency = urgency; }
}

package com.rpindustries.chemtrack.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;

public class BatchChemicalUsageRequest {
    @NotBlank(message = "chemicalId is required")
    private String chemicalId;

    @NotNull(message = "quantityUsed is required")
    @DecimalMin(value = "0.001", message = "quantityUsed must be greater than zero")
    private BigDecimal quantityUsed;

    public String getChemicalId() { return chemicalId; }
    public void setChemicalId(String chemicalId) { this.chemicalId = chemicalId; }

    public BigDecimal getQuantityUsed() { return quantityUsed; }
    public void setQuantityUsed(BigDecimal quantityUsed) { this.quantityUsed = quantityUsed; }
}

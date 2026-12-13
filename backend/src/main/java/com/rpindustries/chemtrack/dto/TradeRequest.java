package com.rpindustries.chemtrack.dto;

import com.rpindustries.chemtrack.entity.GstType;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;
import java.time.LocalDate;

public class TradeRequest {

    @NotBlank(message = "chemicalId is required")
    private String chemicalId;

    @NotNull(message = "requestedVolume is required")
    @DecimalMin(value = "0.001", message = "requestedVolume must be greater than zero")
    private BigDecimal requestedVolume;

    private Long supplierId;
    private Long customerId;
    private String lotNumber;
    private LocalDate expiryDate;
    private GstType gstType = GstType.INTRA_STATE_CGST_SGST;

    public String getChemicalId() { return chemicalId; }
    public void setChemicalId(String chemicalId) { this.chemicalId = chemicalId; }

    public BigDecimal getRequestedVolume() { return requestedVolume; }
    public void setRequestedVolume(BigDecimal requestedVolume) { this.requestedVolume = requestedVolume; }

    public Long getSupplierId() { return supplierId; }
    public void setSupplierId(Long supplierId) { this.supplierId = supplierId; }

    public Long getCustomerId() { return customerId; }
    public void setCustomerId(Long customerId) { this.customerId = customerId; }

    public String getLotNumber() { return lotNumber; }
    public void setLotNumber(String lotNumber) { this.lotNumber = lotNumber; }

    public LocalDate getExpiryDate() { return expiryDate; }
    public void setExpiryDate(LocalDate expiryDate) { this.expiryDate = expiryDate; }

    public GstType getGstType() { return gstType; }
    public void setGstType(GstType gstType) { this.gstType = gstType; }
}

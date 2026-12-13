package com.rpindustries.chemtrack.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public class TradeResponse {
    private String message;
    private String transactionType;
    private String invoiceNumber;
    private String chemicalId;
    private String chemicalName;
    private String lotNumber;
    private BigDecimal volume;
    private BigDecimal updatedStock;
    private BigDecimal totalAmount;
    private LocalDateTime timestamp;

    public TradeResponse() {}

    public TradeResponse(String message, String transactionType, String invoiceNumber,
                         String chemicalId, String chemicalName, String lotNumber,
                         BigDecimal volume, BigDecimal updatedStock, BigDecimal totalAmount,
                         LocalDateTime timestamp) {
        this.message = message;
        this.transactionType = transactionType;
        this.invoiceNumber = invoiceNumber;
        this.chemicalId = chemicalId;
        this.chemicalName = chemicalName;
        this.lotNumber = lotNumber;
        this.volume = volume;
        this.updatedStock = updatedStock;
        this.totalAmount = totalAmount;
        this.timestamp = timestamp;
    }

    public String getMessage() { return message; }
    public void setMessage(String message) { this.message = message; }

    public String getTransactionType() { return transactionType; }
    public void setTransactionType(String transactionType) { this.transactionType = transactionType; }

    public String getInvoiceNumber() { return invoiceNumber; }
    public void setInvoiceNumber(String invoiceNumber) { this.invoiceNumber = invoiceNumber; }

    public String getChemicalId() { return chemicalId; }
    public void setChemicalId(String chemicalId) { this.chemicalId = chemicalId; }

    public String getChemicalName() { return chemicalName; }
    public void setChemicalName(String chemicalName) { this.chemicalName = chemicalName; }

    public String getLotNumber() { return lotNumber; }
    public void setLotNumber(String lotNumber) { this.lotNumber = lotNumber; }

    public BigDecimal getVolume() { return volume; }
    public void setVolume(BigDecimal volume) { this.volume = volume; }

    public BigDecimal getUpdatedStock() { return updatedStock; }
    public void setUpdatedStock(BigDecimal updatedStock) { this.updatedStock = updatedStock; }

    public BigDecimal getTotalAmount() { return totalAmount; }
    public void setTotalAmount(BigDecimal totalAmount) { this.totalAmount = totalAmount; }

    public LocalDateTime getTimestamp() { return timestamp; }
    public void setTimestamp(LocalDateTime timestamp) { this.timestamp = timestamp; }
}

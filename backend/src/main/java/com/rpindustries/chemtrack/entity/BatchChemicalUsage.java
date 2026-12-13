package com.rpindustries.chemtrack.entity;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "batch_chemical_usages")
public class BatchChemicalUsage {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "batch_id", nullable = false, length = 40)
    private String batchId;

    @Column(name = "chemical_id", nullable = false, length = 30)
    private String chemicalId;

    @Column(name = "chemical_name", nullable = false, length = 120)
    private String chemicalName;

    @Column(name = "stock_lot_id")
    private Long stockLotId;

    @Column(name = "lot_number", length = 60)
    private String lotNumber;

    @Column(name = "quantity_used", nullable = false, precision = 14, scale = 3)
    private BigDecimal quantityUsed;

    @Column(nullable = false, length = 20)
    private String unit;

    @Column(name = "logged_by_username", nullable = false, length = 60)
    private String loggedByUsername;

    @Column(name = "used_at", nullable = false)
    private LocalDateTime usedAt = LocalDateTime.now();

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getBatchId() { return batchId; }
    public void setBatchId(String batchId) { this.batchId = batchId; }

    public String getChemicalId() { return chemicalId; }
    public void setChemicalId(String chemicalId) { this.chemicalId = chemicalId; }

    public String getChemicalName() { return chemicalName; }
    public void setChemicalName(String chemicalName) { this.chemicalName = chemicalName; }

    public Long getStockLotId() { return stockLotId; }
    public void setStockLotId(Long stockLotId) { this.stockLotId = stockLotId; }

    public String getLotNumber() { return lotNumber; }
    public void setLotNumber(String lotNumber) { this.lotNumber = lotNumber; }

    public BigDecimal getQuantityUsed() { return quantityUsed; }
    public void setQuantityUsed(BigDecimal quantityUsed) { this.quantityUsed = quantityUsed; }

    public String getUnit() { return unit; }
    public void setUnit(String unit) { this.unit = unit; }

    public String getLoggedByUsername() { return loggedByUsername; }
    public void setLoggedByUsername(String loggedByUsername) { this.loggedByUsername = loggedByUsername; }

    public LocalDateTime getUsedAt() { return usedAt; }
    public void setUsedAt(LocalDateTime usedAt) { this.usedAt = usedAt; }
}

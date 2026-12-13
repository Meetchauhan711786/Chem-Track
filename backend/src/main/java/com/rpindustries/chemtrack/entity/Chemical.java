package com.rpindustries.chemtrack.entity;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(name = "chemicals")
public class Chemical {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "chemical_id", nullable = false, unique = true, length = 30)
    private String chemicalId;

    @Column(nullable = false, length = 120)
    private String name;

    @Column(name = "cas_number", nullable = false, length = 40)
    private String casNumber;

    @Column(name = "hsn_code", nullable = false, length = 20)
    private String hsnCode = "2901";

    @Enumerated(EnumType.STRING)
    @Column(name = "hazard_class", nullable = false, columnDefinition = "VARCHAR(30)")
    private HazardClass hazardClass = HazardClass.GENERAL;

    @Column(name = "lot_number", length = 50)
    private String lotNumber;

    @Column(name = "expiry_date")
    private LocalDate expiryDate;

    @Column(nullable = false, precision = 14, scale = 2)
    private BigDecimal price = BigDecimal.ZERO;

    @Column(nullable = false, precision = 14, scale = 3)
    private BigDecimal stock = BigDecimal.ZERO;

    @Column(nullable = false, length = 20)
    private String unit;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, columnDefinition = "VARCHAR(30)")
    private ChemicalStatus status = ChemicalStatus.APPROVED;

    @Column(name = "low_stock_threshold", nullable = false, precision = 14, scale = 3)
    private BigDecimal lowStockThreshold = new BigDecimal("150.000");

    @Column(name = "sds_file_name", length = 255)
    private String sdsFileName;

    @Column(name = "sds_stored_path", length = 500)
    private String sdsStoredPath;

    @Column(name = "updated_at")
    private LocalDateTime updatedAt;

    @PrePersist
    @PreUpdate
    public void touch() {
        this.updatedAt = LocalDateTime.now();
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getChemicalId() { return chemicalId; }
    public void setChemicalId(String chemicalId) { this.chemicalId = chemicalId; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public String getCasNumber() { return casNumber; }
    public void setCasNumber(String casNumber) { this.casNumber = casNumber; }

    public String getHsnCode() { return hsnCode; }
    public void setHsnCode(String hsnCode) { this.hsnCode = hsnCode; }

    public HazardClass getHazardClass() { return hazardClass; }
    public void setHazardClass(HazardClass hazardClass) { this.hazardClass = hazardClass; }

    public String getLotNumber() { return lotNumber; }
    public void setLotNumber(String lotNumber) { this.lotNumber = lotNumber; }

    public LocalDate getExpiryDate() { return expiryDate; }
    public void setExpiryDate(LocalDate expiryDate) { this.expiryDate = expiryDate; }

    public BigDecimal getPrice() { return price; }
    public void setPrice(BigDecimal price) { this.price = price; }

    public BigDecimal getStock() { return stock; }
    public void setStock(BigDecimal stock) { this.stock = stock; }

    public String getUnit() { return unit; }
    public void setUnit(String unit) { this.unit = unit; }

    public ChemicalStatus getStatus() { return status; }
    public void setStatus(ChemicalStatus status) { this.status = status; }

    public BigDecimal getLowStockThreshold() { return lowStockThreshold; }
    public void setLowStockThreshold(BigDecimal lowStockThreshold) { this.lowStockThreshold = lowStockThreshold; }

    public String getSdsFileName() { return sdsFileName; }
    public void setSdsFileName(String sdsFileName) { this.sdsFileName = sdsFileName; }

    public String getSdsStoredPath() { return sdsStoredPath; }
    public void setSdsStoredPath(String sdsStoredPath) { this.sdsStoredPath = sdsStoredPath; }

    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }
}

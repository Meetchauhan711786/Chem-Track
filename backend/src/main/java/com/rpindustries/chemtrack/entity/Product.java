package com.rpindustries.chemtrack.entity;

import com.fasterxml.jackson.annotation.JsonManagedReference;
import jakarta.persistence.*;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "products")
public class Product {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "product_code", nullable = false, unique = true, length = 30)
    private String productCode;

    @Column(nullable = false, length = 150)
    private String name;

    @Column(nullable = false, length = 20)
    private String unit = "kg";

    @Column(name = "standard_batch_size", nullable = false, precision = 14, scale = 3)
    private BigDecimal standardBatchSize = new BigDecimal("500.000");

    @Column(name = "purity_min", nullable = false, precision = 6, scale = 2)
    private BigDecimal purityMin = new BigDecimal("98.50");

    @Column(name = "purity_max", nullable = false, precision = 6, scale = 2)
    private BigDecimal purityMax = new BigDecimal("100.00");

    @Column(name = "moisture_min", nullable = false, precision = 6, scale = 2)
    private BigDecimal moistureMin = BigDecimal.ZERO;

    @Column(name = "moisture_max", nullable = false, precision = 6, scale = 2)
    private BigDecimal moistureMax = new BigDecimal("1.00");

    @Column(name = "ph_min", nullable = false, precision = 5, scale = 2)
    private BigDecimal phMin = new BigDecimal("6.50");

    @Column(name = "ph_max", nullable = false, precision = 5, scale = 2)
    private BigDecimal phMax = new BigDecimal("7.50");

    @Column(name = "hsn_code", nullable = false, length = 20)
    private String hsnCode = "2933";

    @Column(name = "unit_price", nullable = false, precision = 14, scale = 2)
    private BigDecimal unitPrice = new BigDecimal("1200.00");

    @OneToMany(mappedBy = "product", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.EAGER)
    @JsonManagedReference
    private List<ProductBomItem> bomItems = new ArrayList<>();

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getProductCode() { return productCode; }
    public void setProductCode(String productCode) { this.productCode = productCode; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public String getUnit() { return unit; }
    public void setUnit(String unit) { this.unit = unit; }

    public BigDecimal getStandardBatchSize() { return standardBatchSize; }
    public void setStandardBatchSize(BigDecimal standardBatchSize) { this.standardBatchSize = standardBatchSize; }

    public BigDecimal getPurityMin() { return purityMin; }
    public void setPurityMin(BigDecimal purityMin) { this.purityMin = purityMin; }

    public BigDecimal getPurityMax() { return purityMax; }
    public void setPurityMax(BigDecimal purityMax) { this.purityMax = purityMax; }

    public BigDecimal getMoistureMin() { return moistureMin; }
    public void setMoistureMin(BigDecimal moistureMin) { this.moistureMin = moistureMin; }

    public BigDecimal getMoistureMax() { return moistureMax; }
    public void setMoistureMax(BigDecimal moistureMax) { this.moistureMax = moistureMax; }

    public BigDecimal getPhMin() { return phMin; }
    public void setPhMin(BigDecimal phMin) { this.phMin = phMin; }

    public BigDecimal getPhMax() { return phMax; }
    public void setPhMax(BigDecimal phMax) { this.phMax = phMax; }

    public String getHsnCode() { return hsnCode; }
    public void setHsnCode(String hsnCode) { this.hsnCode = hsnCode; }

    public BigDecimal getUnitPrice() { return unitPrice; }
    public void setUnitPrice(BigDecimal unitPrice) { this.unitPrice = unitPrice; }

    public List<ProductBomItem> getBomItems() { return bomItems; }
    public void setBomItems(List<ProductBomItem> bomItems) { this.bomItems = bomItems; }
}

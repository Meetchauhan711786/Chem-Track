package com.rpindustries.chemtrack.entity;

import com.fasterxml.jackson.annotation.JsonBackReference;
import jakarta.persistence.*;
import java.math.BigDecimal;

@Entity
@Table(name = "product_bom_items")
public class ProductBomItem {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "product_id", nullable = false)
    @JsonBackReference
    private Product product;

    @Column(name = "chemical_id", nullable = false, length = 30)
    private String chemicalId;

    @Column(name = "chemical_name", nullable = false, length = 120)
    private String chemicalName;

    @Column(name = "standard_quantity", nullable = false, precision = 14, scale = 3)
    private BigDecimal standardQuantity;

    @Column(nullable = false, length = 20)
    private String unit;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Product getProduct() { return product; }
    public void setProduct(Product product) { this.product = product; }

    public String getChemicalId() { return chemicalId; }
    public void setChemicalId(String chemicalId) { this.chemicalId = chemicalId; }

    public String getChemicalName() { return chemicalName; }
    public void setChemicalName(String chemicalName) { this.chemicalName = chemicalName; }

    public BigDecimal getStandardQuantity() { return standardQuantity; }
    public void setStandardQuantity(BigDecimal standardQuantity) { this.standardQuantity = standardQuantity; }

    public String getUnit() { return unit; }
    public void setUnit(String unit) { this.unit = unit; }
}

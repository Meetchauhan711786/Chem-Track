package com.rpindustries.chemtrack.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

@JsonIgnoreProperties(ignoreUnknown = false)
public class ProductRequest {

    @NotBlank private String productCode;
    @NotBlank private String name;
    @NotBlank private String unit = "kg";
    @NotNull @DecimalMin("0.001") private BigDecimal standardBatchSize = new BigDecimal("500.000");
    @NotNull private BigDecimal purityMin = new BigDecimal("98.50");
    @NotNull private BigDecimal purityMax = new BigDecimal("100.00");
    @NotNull private BigDecimal moistureMin = BigDecimal.ZERO;
    @NotNull private BigDecimal moistureMax = new BigDecimal("1.00");
    @NotNull private BigDecimal phMin = new BigDecimal("6.50");
    @NotNull private BigDecimal phMax = new BigDecimal("7.50");
    @NotBlank private String hsnCode = "2933";
    @NotNull @DecimalMin("0.01") private BigDecimal unitPrice = new BigDecimal("1200.00");

    @Valid
    private List<BomItemInput> bomItems = new ArrayList<>();

    public static class BomItemInput {
        @NotBlank private String chemicalId;
        @NotNull @DecimalMin("0.001") private BigDecimal standardQuantity;

        public String getChemicalId() { return chemicalId; }
        public void setChemicalId(String chemicalId) { this.chemicalId = chemicalId; }
        public BigDecimal getStandardQuantity() { return standardQuantity; }
        public void setStandardQuantity(BigDecimal standardQuantity) { this.standardQuantity = standardQuantity; }
    }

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
    public List<BomItemInput> getBomItems() { return bomItems; }
    public void setBomItems(List<BomItemInput> bomItems) { this.bomItems = bomItems; }
}

package com.rpindustries.chemtrack.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.rpindustries.chemtrack.entity.HazardClass;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;

@JsonIgnoreProperties(ignoreUnknown = false)
public class CreateChemicalRequest {

    @NotBlank(message = "Chemical ID is required")
    private String chemicalId;

    @NotBlank(message = "Chemical name is required")
    private String name;

    @NotBlank(message = "CAS number is required")
    private String casNumber;

    private String hsnCode = "2901";

    @NotNull(message = "Hazard class is required")
    private HazardClass hazardClass = HazardClass.GENERAL;

    @NotNull(message = "Price is required")
    @DecimalMin(value = "0.01", message = "Price must be positive")
    private BigDecimal price;

    @NotBlank(message = "Unit is required")
    private String unit;

    @NotNull(message = "Low stock threshold is required")
    @DecimalMin(value = "0.000", message = "Threshold cannot be negative")
    private BigDecimal lowStockThreshold = new BigDecimal("150.000");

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

    public BigDecimal getPrice() { return price; }
    public void setPrice(BigDecimal price) { this.price = price; }

    public String getUnit() { return unit; }
    public void setUnit(String unit) { this.unit = unit; }

    public BigDecimal getLowStockThreshold() { return lowStockThreshold; }
    public void setLowStockThreshold(BigDecimal lowStockThreshold) { this.lowStockThreshold = lowStockThreshold; }
}

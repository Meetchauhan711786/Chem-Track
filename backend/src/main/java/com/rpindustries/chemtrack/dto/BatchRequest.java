package com.rpindustries.chemtrack.dto;

import com.rpindustries.chemtrack.entity.BatchStatus;
import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

public class BatchRequest {

    @NotBlank(message = "Batch ID is required")
    private String batchId;

    private Long productId;
    private String chemicalName;

    @NotNull(message = "Quantity is required")
    @DecimalMin(value = "0.001", message = "Quantity must be greater than zero")
    private BigDecimal quantity;

    private String unit = "kg";

    @NotNull(message = "Initial Status is required")
    private BatchStatus initialStatus = BatchStatus.IN_TESTING;

    private Boolean useProductBom = false;

    @Valid
    private List<BatchChemicalUsageRequest> chemicalUsages = new ArrayList<>();

    public String getBatchId() { return batchId; }
    public void setBatchId(String batchId) { this.batchId = batchId; }

    public Long getProductId() { return productId; }
    public void setProductId(Long productId) { this.productId = productId; }

    public String getChemicalName() { return chemicalName; }
    public void setChemicalName(String chemicalName) { this.chemicalName = chemicalName; }

    public BigDecimal getQuantity() { return quantity; }
    public void setQuantity(BigDecimal quantity) { this.quantity = quantity; }

    public String getUnit() { return unit; }
    public void setUnit(String unit) { this.unit = unit; }

    public BatchStatus getInitialStatus() { return initialStatus; }
    public void setInitialStatus(BatchStatus initialStatus) { this.initialStatus = initialStatus; }

    public Boolean getUseProductBom() { return useProductBom; }
    public void setUseProductBom(Boolean useProductBom) { this.useProductBom = useProductBom; }

    public List<BatchChemicalUsageRequest> getChemicalUsages() { return chemicalUsages; }
    public void setChemicalUsages(List<BatchChemicalUsageRequest> chemicalUsages) { this.chemicalUsages = chemicalUsages; }
}

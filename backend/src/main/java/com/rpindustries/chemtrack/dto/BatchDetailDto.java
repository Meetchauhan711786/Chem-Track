package com.rpindustries.chemtrack.dto;

import com.rpindustries.chemtrack.entity.BatchChemicalUsage;
import com.rpindustries.chemtrack.entity.ProductionBatch;
import com.rpindustries.chemtrack.entity.QcInspection;

import java.util.List;

public class BatchDetailDto {
    private ProductionBatch batch;
    private List<BatchChemicalUsage> chemicalUsages;
    private QcInspection qcInspection;

    public BatchDetailDto(ProductionBatch batch, List<BatchChemicalUsage> chemicalUsages, QcInspection qcInspection) {
        this.batch = batch;
        this.chemicalUsages = chemicalUsages;
        this.qcInspection = qcInspection;
    }

    public ProductionBatch getBatch() { return batch; }
    public List<BatchChemicalUsage> getChemicalUsages() { return chemicalUsages; }
    public QcInspection getQcInspection() { return qcInspection; }
}

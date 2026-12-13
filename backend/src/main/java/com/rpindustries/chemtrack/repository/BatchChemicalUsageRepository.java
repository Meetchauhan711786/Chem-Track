package com.rpindustries.chemtrack.repository;

import com.rpindustries.chemtrack.entity.BatchChemicalUsage;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface BatchChemicalUsageRepository extends JpaRepository<BatchChemicalUsage, Long> {
    List<BatchChemicalUsage> findByBatchIdOrderByUsedAtDesc(String batchId);
}

package com.rpindustries.chemtrack.repository;

import com.rpindustries.chemtrack.entity.BatchStatus;
import com.rpindustries.chemtrack.entity.ProductionBatch;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface ProductionBatchRepository extends JpaRepository<ProductionBatch, Long> {
    Optional<ProductionBatch> findByBatchId(String batchId);
    List<ProductionBatch> findAllByOrderByCreatedAtDesc();
    Page<ProductionBatch> findAllByOrderByCreatedAtDesc(Pageable pageable);
    long countByQcStatus(BatchStatus qcStatus);
}

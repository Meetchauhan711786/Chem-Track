package com.rpindustries.chemtrack.repository;

import com.rpindustries.chemtrack.entity.QcInspection;
import com.rpindustries.chemtrack.entity.QcStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface QcInspectionRepository extends JpaRepository<QcInspection, Long> {
    Optional<QcInspection> findByBatchId(String batchId);
    long countByStatusNotIn(java.util.Collection<QcStatus> statuses);
    long countByStatus(QcStatus status);
}

package com.rpindustries.chemtrack.repository;

import com.rpindustries.chemtrack.entity.CoverageStatus;
import com.rpindustries.chemtrack.entity.ShiftCoverageNotice;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ShiftCoverageNoticeRepository extends JpaRepository<ShiftCoverageNotice, Long> {
    List<ShiftCoverageNotice> findAllByOrderByAbsenceDateAscCreatedAtDesc();
    long countByStatus(CoverageStatus status);
}

package com.rpindustries.chemtrack.repository;

import com.rpindustries.chemtrack.entity.Chemical;
import com.rpindustries.chemtrack.entity.ChemicalStatus;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface ChemicalRepository extends JpaRepository<Chemical, Long> {

    Optional<Chemical> findByChemicalId(String chemicalId);

    Page<Chemical> findAllByOrderByChemicalIdAsc(Pageable pageable);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT c FROM Chemical c WHERE c.chemicalId = :chemicalId")
    Optional<Chemical> findByChemicalIdForUpdate(@Param("chemicalId") String chemicalId);

    @Query("SELECT COUNT(c) FROM Chemical c WHERE c.stock <= c.lowStockThreshold OR c.status = :expiredStatus")
    long countLowOrExpired(@Param("expiredStatus") ChemicalStatus expiredStatus);

    @Query("SELECT c FROM Chemical c WHERE c.stock <= c.lowStockThreshold")
    List<Chemical> findLowStockChemicals();
}

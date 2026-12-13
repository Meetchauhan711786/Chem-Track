package com.rpindustries.chemtrack.repository;

import com.rpindustries.chemtrack.entity.LotStatus;
import com.rpindustries.chemtrack.entity.StockLot;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface StockLotRepository extends JpaRepository<StockLot, Long> {

    List<StockLot> findByChemicalIdOrderByExpiryDateAsc(String chemicalId);

    Optional<StockLot> findByLotNumber(String lotNumber);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT l FROM StockLot l WHERE l.chemicalId = :chemicalId " +
           "AND l.status = com.rpindustries.chemtrack.entity.LotStatus.ACTIVE " +
           "AND l.remainingQuantity > 0 " +
           "AND l.expiryDate >= :today " +
           "ORDER BY l.expiryDate ASC, l.id ASC")
    List<StockLot> findConsumableLotsFefoForUpdate(@Param("chemicalId") String chemicalId,
                                                   @Param("today") LocalDate today);

    @Query("SELECT COALESCE(SUM(l.remainingQuantity), 0) FROM StockLot l " +
           "WHERE l.chemicalId = :chemicalId " +
           "AND l.status = com.rpindustries.chemtrack.entity.LotStatus.ACTIVE " +
           "AND l.expiryDate >= :today")
    BigDecimal sumActiveNonExpiredStock(@Param("chemicalId") String chemicalId, @Param("today") LocalDate today);

    @Query("SELECT l FROM StockLot l WHERE l.status = com.rpindustries.chemtrack.entity.LotStatus.ACTIVE " +
           "AND l.remainingQuantity > 0 AND l.expiryDate <= :cutoff ORDER BY l.expiryDate ASC")
    List<StockLot> findLotsExpiringOnOrBefore(@Param("cutoff") LocalDate cutoff);
}

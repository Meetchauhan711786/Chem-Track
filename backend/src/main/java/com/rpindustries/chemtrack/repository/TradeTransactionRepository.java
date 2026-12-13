package com.rpindustries.chemtrack.repository;

import com.rpindustries.chemtrack.entity.TradeTransaction;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface TradeTransactionRepository extends JpaRepository<TradeTransaction, Long> {
    List<TradeTransaction> findAllByOrderByCreatedAtDesc();
    Page<TradeTransaction> findAllByOrderByCreatedAtDesc(Pageable pageable);
}

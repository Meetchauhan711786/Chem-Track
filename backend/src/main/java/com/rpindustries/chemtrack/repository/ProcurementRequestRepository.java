package com.rpindustries.chemtrack.repository;

import com.rpindustries.chemtrack.entity.ProcurementRequest;
import com.rpindustries.chemtrack.entity.RequestStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ProcurementRequestRepository extends JpaRepository<ProcurementRequest, Long> {
    List<ProcurementRequest> findAllByOrderByCreatedAtDesc();
    List<ProcurementRequest> findByRequestedByUsernameOrderByCreatedAtDesc(String username);
    long countByStatus(RequestStatus status);
}

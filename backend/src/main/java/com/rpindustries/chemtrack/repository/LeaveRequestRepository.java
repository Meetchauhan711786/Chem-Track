package com.rpindustries.chemtrack.repository;

import com.rpindustries.chemtrack.entity.LeaveRequest;
import com.rpindustries.chemtrack.entity.LeaveStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface LeaveRequestRepository extends JpaRepository<LeaveRequest, Long> {
    List<LeaveRequest> findAllByOrderByCreatedAtDesc();
    List<LeaveRequest> findByUserIdOrderByCreatedAtDesc(Long userId);
    List<LeaveRequest> findByUserIdInOrderByCreatedAtDesc(List<Long> userIds);
    long countByStatus(LeaveStatus status);
}

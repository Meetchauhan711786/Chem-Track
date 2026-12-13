package com.rpindustries.chemtrack.repository;

import com.rpindustries.chemtrack.entity.LeaveBalance;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface LeaveBalanceRepository extends JpaRepository<LeaveBalance, Long> {
    Optional<LeaveBalance> findByUserIdAndLeaveYear(Long userId, Integer leaveYear);
    List<LeaveBalance> findByLeaveYear(Integer leaveYear);
}

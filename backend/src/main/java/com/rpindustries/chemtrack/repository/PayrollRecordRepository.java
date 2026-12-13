package com.rpindustries.chemtrack.repository;

import com.rpindustries.chemtrack.entity.PayrollRecord;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface PayrollRecordRepository extends JpaRepository<PayrollRecord, Long> {
    Optional<PayrollRecord> findByUserIdAndPayrollMonth(Long userId, String payrollMonth);
    List<PayrollRecord> findByPayrollMonthOrderByUsernameAsc(String payrollMonth);
    List<PayrollRecord> findByUsernameOrderByPayrollMonthDesc(String username);
    List<PayrollRecord> findAllByOrderByPayrollMonthDescUsernameAsc();
}

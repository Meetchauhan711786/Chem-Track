package com.rpindustries.chemtrack;

import com.rpindustries.chemtrack.entity.*;
import com.rpindustries.chemtrack.repository.*;
import com.rpindustries.chemtrack.service.AuditService;
import com.rpindustries.chemtrack.service.LeaveService;
import com.rpindustries.chemtrack.service.PayrollService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class LeaveAndPayrollServiceTest {

    @Mock private PayrollRecordRepository payrollRepo;
    @Mock private UserAccountRepository userRepo;
    @Mock private LeaveBalanceRepository leaveBalanceRepo;
    @Mock private LeaveRequestRepository leaveRequestRepo;
    @Mock private ShiftCoverageNoticeRepository coverageRepo;
    @Mock private AuditService auditService;

    @Test
    void unusedMonthlyExtraLeavesEncashBonus_andEmergencyLeavesDeductSalary() {
        LeaveService leaveService = new LeaveService(
                leaveBalanceRepo, leaveRequestRepo, coverageRepo, userRepo, auditService,
                8, 7, 5, 10, 2);

        PayrollService payrollService = new PayrollService(
                payrollRepo, userRepo, leaveBalanceRepo, leaveService, auditService);

        UserAccount worker = new UserAccount();
        worker.setId(42L);
        worker.setUsername("worker1");
        worker.setFullName("Ramesh Chauhan");
        worker.setActive(true);
        worker.setBaseSalaryInr(new BigDecimal("30000.00"));

        LeaveBalance balance = new LeaveBalance();
        balance.setUserId(42L);
        balance.setUsername("worker1");
        balance.setFullName("Ramesh Chauhan");
        balance.setLeaveYear(2026);
        balance.setMonthlyExtraAllocated(2);
        balance.setMonthlyExtraUsed(1);
        balance.setEmergencyUsed(2);

        when(userRepo.findAll()).thenReturn(List.of(worker));
        when(payrollRepo.findByUserIdAndPayrollMonth(42L, "2026-11")).thenReturn(Optional.empty());
        when(leaveBalanceRepo.findByUserIdAndLeaveYear(42L, 2026)).thenReturn(Optional.of(balance));
        when(payrollRepo.save(any())).thenAnswer(inv -> inv.getArgument(0));

        List<PayrollRecord> processed = payrollService.processMonthlyPayroll("2026-11", "admin");
        assertEquals(1, processed.size());

        PayrollRecord rec = processed.get(0);
        assertEquals(1, rec.getEncashedDays());
        assertEquals(new BigDecimal("1000.00"), rec.getEncashmentBonusInr());
        assertEquals(2, rec.getEmergencyDays());
        assertEquals(new BigDecimal("2000.00"), rec.getEmergencyDeductionInr());
        assertEquals(new BigDecimal("29000.00"), rec.getNetSalaryInr());

        assertEquals(0, balance.getMonthlyExtraUsed());
        assertEquals(0, balance.getEmergencyUsed());
    }
}

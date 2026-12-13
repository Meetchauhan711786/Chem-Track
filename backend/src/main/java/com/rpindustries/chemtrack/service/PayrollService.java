package com.rpindustries.chemtrack.service;

import com.rpindustries.chemtrack.entity.*;
import com.rpindustries.chemtrack.repository.LeaveBalanceRepository;
import com.rpindustries.chemtrack.repository.PayrollRecordRepository;
import com.rpindustries.chemtrack.repository.UserAccountRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.List;

@Service
public class PayrollService {

    private static final BigDecimal THIRTY_DAYS = new BigDecimal("30");

    private final PayrollRecordRepository payrollRepo;
    private final UserAccountRepository userRepo;
    private final LeaveBalanceRepository leaveBalanceRepo;
    private final LeaveService leaveService;
    private final AuditService auditService;

    public PayrollService(PayrollRecordRepository payrollRepo,
                          UserAccountRepository userRepo,
                          LeaveBalanceRepository leaveBalanceRepo,
                          LeaveService leaveService,
                          AuditService auditService) {
        this.payrollRepo = payrollRepo;
        this.userRepo = userRepo;
        this.leaveBalanceRepo = leaveBalanceRepo;
        this.leaveService = leaveService;
        this.auditService = auditService;
    }

    @Transactional
    public List<PayrollRecord> processMonthlyPayroll(String monthStr, String actorUsername) {
        YearMonth ym = (monthStr != null && !monthStr.isBlank()) ? YearMonth.parse(monthStr) : YearMonth.now();
        String monthKey = ym.toString();

        List<UserAccount> activeUsers = userRepo.findAll().stream()
                .filter(u -> Boolean.TRUE.equals(u.getActive()))
                .toList();

        List<PayrollRecord> results = new ArrayList<>();

        for (UserAccount user : activeUsers) {
            if (payrollRepo.findByUserIdAndPayrollMonth(user.getId(), monthKey).isPresent()) {
                results.add(payrollRepo.findByUserIdAndPayrollMonth(user.getId(), monthKey).get());
                continue;
            }

            LeaveBalance bal = leaveService.ensureBalanceForUser(user, ym.getYear());
            BigDecimal baseSalary = user.getBaseSalaryInr() != null
                    ? user.getBaseSalaryInr() : new BigDecimal("30000.00");
            BigDecimal dailyRate = baseSalary.divide(THIRTY_DAYS, 2, RoundingMode.HALF_UP);

            int encashedDays = bal.getMonthlyExtraRemaining();
            BigDecimal encashmentBonus = dailyRate.multiply(BigDecimal.valueOf(encashedDays))
                    .setScale(2, RoundingMode.HALF_UP);

            int emergencyDays = bal.getEmergencyUsed() != null ? bal.getEmergencyUsed() : 0;
            BigDecimal emergencyDeduction = dailyRate.multiply(BigDecimal.valueOf(emergencyDays))
                    .setScale(2, RoundingMode.HALF_UP);

            BigDecimal netSalary = baseSalary.add(encashmentBonus).subtract(emergencyDeduction)
                    .max(BigDecimal.ZERO)
                    .setScale(2, RoundingMode.HALF_UP);

            PayrollRecord rec = new PayrollRecord();
            rec.setUserId(user.getId());
            rec.setUsername(user.getUsername());
            rec.setFullName(user.getFullName());
            rec.setPayrollMonth(monthKey);
            rec.setBaseSalaryInr(baseSalary);
            rec.setEncashedDays(encashedDays);
            rec.setEncashmentBonusInr(encashmentBonus);
            rec.setEmergencyDays(emergencyDays);
            rec.setEmergencyDeductionInr(emergencyDeduction);
            rec.setNetSalaryInr(netSalary);
            rec.setStatus(PayrollStatus.PROCESSED);
            rec.setProcessedByUsername(actorUsername);
            rec.setProcessedAt(LocalDateTime.now());
            results.add(payrollRepo.save(rec));

            bal.setMonthlyExtraUsed(0);
            bal.setEmergencyUsed(0);
            bal.setLastAccrualMonth(monthKey);
            leaveBalanceRepo.save(bal);
        }

        auditService.log(AuditAction.RUN_PAYROLL, "PayrollRecord", monthKey,
                "Processed monthly payroll & leave encashment for " + results.size() + " staff");
        return results;
    }

    public List<PayrollRecord> getPayrollForUser(String username, Role role) {
        if (role == Role.ADMIN || role == Role.MANAGER) {
            return payrollRepo.findAllByOrderByPayrollMonthDescUsernameAsc();
        }
        return payrollRepo.findByUsernameOrderByPayrollMonthDesc(username);
    }
}

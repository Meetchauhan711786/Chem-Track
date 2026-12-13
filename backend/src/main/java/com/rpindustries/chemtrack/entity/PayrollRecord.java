package com.rpindustries.chemtrack.entity;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(
        name = "payroll_records",
        uniqueConstraints = @UniqueConstraint(columnNames = {"user_id", "payroll_month"})
)
public class PayrollRecord {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "user_id", nullable = false)
    private Long userId;

    @Column(nullable = false, length = 60)
    private String username;

    @Column(name = "full_name", nullable = false, length = 120)
    private String fullName;

    @Column(name = "payroll_month", nullable = false, length = 10)
    private String payrollMonth;

    @Column(name = "base_salary_inr", nullable = false, precision = 14, scale = 2)
    private BigDecimal baseSalaryInr;

    @Column(name = "encashed_days", nullable = false)
    private Integer encashedDays = 0;

    @Column(name = "encashment_bonus_inr", nullable = false, precision = 14, scale = 2)
    private BigDecimal encashmentBonusInr = BigDecimal.ZERO;

    @Column(name = "emergency_days", nullable = false)
    private Integer emergencyDays = 0;

    @Column(name = "emergency_deduction_inr", nullable = false, precision = 14, scale = 2)
    private BigDecimal emergencyDeductionInr = BigDecimal.ZERO;

    @Column(name = "net_salary_inr", nullable = false, precision = 14, scale = 2)
    private BigDecimal netSalaryInr;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, columnDefinition = "VARCHAR(20)")
    private PayrollStatus status = PayrollStatus.PROCESSED;

    @Column(name = "processed_by_username", nullable = false, length = 60)
    private String processedByUsername;

    @Column(name = "processed_at", nullable = false)
    private LocalDateTime processedAt = LocalDateTime.now();

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Long getUserId() { return userId; }
    public void setUserId(Long userId) { this.userId = userId; }

    public String getUsername() { return username; }
    public void setUsername(String username) { this.username = username; }

    public String getFullName() { return fullName; }
    public void setFullName(String fullName) { this.fullName = fullName; }

    public String getPayrollMonth() { return payrollMonth; }
    public void setPayrollMonth(String payrollMonth) { this.payrollMonth = payrollMonth; }

    public BigDecimal getBaseSalaryInr() { return baseSalaryInr; }
    public void setBaseSalaryInr(BigDecimal baseSalaryInr) { this.baseSalaryInr = baseSalaryInr; }

    public Integer getEncashedDays() { return encashedDays; }
    public void setEncashedDays(Integer encashedDays) { this.encashedDays = encashedDays; }

    public BigDecimal getEncashmentBonusInr() { return encashmentBonusInr; }
    public void setEncashmentBonusInr(BigDecimal encashmentBonusInr) { this.encashmentBonusInr = encashmentBonusInr; }

    public Integer getEmergencyDays() { return emergencyDays; }
    public void setEmergencyDays(Integer emergencyDays) { this.emergencyDays = emergencyDays; }

    public BigDecimal getEmergencyDeductionInr() { return emergencyDeductionInr; }
    public void setEmergencyDeductionInr(BigDecimal emergencyDeductionInr) { this.emergencyDeductionInr = emergencyDeductionInr; }

    public BigDecimal getNetSalaryInr() { return netSalaryInr; }
    public void setNetSalaryInr(BigDecimal netSalaryInr) { this.netSalaryInr = netSalaryInr; }

    public PayrollStatus getStatus() { return status; }
    public void setStatus(PayrollStatus status) { this.status = status; }

    public String getProcessedByUsername() { return processedByUsername; }
    public void setProcessedByUsername(String processedByUsername) { this.processedByUsername = processedByUsername; }

    public LocalDateTime getProcessedAt() { return processedAt; }
    public void setProcessedAt(LocalDateTime processedAt) { this.processedAt = processedAt; }
}

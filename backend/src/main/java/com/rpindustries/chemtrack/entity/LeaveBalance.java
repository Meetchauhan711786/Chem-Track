package com.rpindustries.chemtrack.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(
        name = "leave_balances",
        uniqueConstraints = @UniqueConstraint(columnNames = {"user_id", "leave_year"})
)
public class LeaveBalance {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "user_id", nullable = false)
    private Long userId;

    @Column(nullable = false, length = 60)
    private String username;

    @Column(name = "full_name", nullable = false, length = 120)
    private String fullName;

    @Column(name = "leave_year", nullable = false)
    private Integer leaveYear;

    @Enumerated(EnumType.STRING)
    @Column(name = "cycle_type", nullable = false, columnDefinition = "VARCHAR(30)")
    private LeaveCycle cycleType = LeaveCycle.YEARLY;

    @Column(name = "sick_allocated", nullable = false)
    private Integer sickAllocated = 8;

    @Column(name = "sick_used", nullable = false)
    private Integer sickUsed = 0;

    @Column(name = "personal_allocated", nullable = false)
    private Integer personalAllocated = 7;

    @Column(name = "personal_used", nullable = false)
    private Integer personalUsed = 0;

    @Column(name = "assigned_allocated", nullable = false)
    private Integer assignedAllocated = 5;

    @Column(name = "assigned_used", nullable = false)
    private Integer assignedUsed = 0;

    @Column(name = "paid_allocated", nullable = false)
    private Integer paidAllocated = 10;

    @Column(name = "paid_used", nullable = false)
    private Integer paidUsed = 0;

    @Column(name = "monthly_extra_allocated", nullable = false)
    private Integer monthlyExtraAllocated = 2;

    @Column(name = "monthly_extra_used", nullable = false)
    private Integer monthlyExtraUsed = 0;

    @Column(name = "emergency_used", nullable = false)
    private Integer emergencyUsed = 0;

    @Column(name = "last_accrual_month", length = 10)
    private String lastAccrualMonth;

    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt = LocalDateTime.now();

    @PrePersist
    @PreUpdate
    public void touch() {
        this.updatedAt = LocalDateTime.now();
    }

    public int getTotalAllocated() {
        return sickAllocated + personalAllocated + assignedAllocated + paidAllocated;
    }

    public int getTotalUsed() {
        return sickUsed + personalUsed + assignedUsed + paidUsed;
    }

    public int getTotalRemaining() {
        return getTotalAllocated() - getTotalUsed();
    }

    public int getMonthlyExtraRemaining() {
        return Math.max(0, monthlyExtraAllocated - monthlyExtraUsed);
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Long getUserId() { return userId; }
    public void setUserId(Long userId) { this.userId = userId; }

    public String getUsername() { return username; }
    public void setUsername(String username) { this.username = username; }

    public String getFullName() { return fullName; }
    public void setFullName(String fullName) { this.fullName = fullName; }

    public Integer getLeaveYear() { return leaveYear; }
    public void setLeaveYear(Integer leaveYear) { this.leaveYear = leaveYear; }

    public LeaveCycle getCycleType() { return cycleType; }
    public void setCycleType(LeaveCycle cycleType) { this.cycleType = cycleType; }

    public Integer getSickAllocated() { return sickAllocated; }
    public void setSickAllocated(Integer sickAllocated) { this.sickAllocated = sickAllocated; }

    public Integer getSickUsed() { return sickUsed; }
    public void setSickUsed(Integer sickUsed) { this.sickUsed = sickUsed; }

    public Integer getPersonalAllocated() { return personalAllocated; }
    public void setPersonalAllocated(Integer personalAllocated) { this.personalAllocated = personalAllocated; }

    public Integer getPersonalUsed() { return personalUsed; }
    public void setPersonalUsed(Integer personalUsed) { this.personalUsed = personalUsed; }

    public Integer getAssignedAllocated() { return assignedAllocated; }
    public void setAssignedAllocated(Integer assignedAllocated) { this.assignedAllocated = assignedAllocated; }

    public Integer getAssignedUsed() { return assignedUsed; }
    public void setAssignedUsed(Integer assignedUsed) { this.assignedUsed = assignedUsed; }

    public Integer getPaidAllocated() { return paidAllocated; }
    public void setPaidAllocated(Integer paidAllocated) { this.paidAllocated = paidAllocated; }

    public Integer getPaidUsed() { return paidUsed; }
    public void setPaidUsed(Integer paidUsed) { this.paidUsed = paidUsed; }

    public Integer getMonthlyExtraAllocated() { return monthlyExtraAllocated; }
    public void setMonthlyExtraAllocated(Integer monthlyExtraAllocated) { this.monthlyExtraAllocated = monthlyExtraAllocated; }

    public Integer getMonthlyExtraUsed() { return monthlyExtraUsed; }
    public void setMonthlyExtraUsed(Integer monthlyExtraUsed) { this.monthlyExtraUsed = monthlyExtraUsed; }

    public Integer getEmergencyUsed() { return emergencyUsed; }
    public void setEmergencyUsed(Integer emergencyUsed) { this.emergencyUsed = emergencyUsed; }

    public String getLastAccrualMonth() { return lastAccrualMonth; }
    public void setLastAccrualMonth(String lastAccrualMonth) { this.lastAccrualMonth = lastAccrualMonth; }

    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }
}

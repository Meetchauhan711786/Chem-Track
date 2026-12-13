package com.rpindustries.chemtrack.dto;

import com.rpindustries.chemtrack.entity.LeaveCycle;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

public class LeaveBalanceUpdateDto {

    @NotNull(message = "Leave year is required")
    private Integer leaveYear;

    @NotNull(message = "Cycle type is required (YEARLY or HALF_YEARLY)")
    private LeaveCycle cycleType;

    @NotNull
    @Min(0)
    private Integer sickAllocated;

    @NotNull
    @Min(0)
    private Integer personalAllocated;

    @NotNull
    @Min(0)
    private Integer assignedAllocated;

    @NotNull
    @Min(0)
    private Integer paidAllocated = 0;

    public Integer getLeaveYear() { return leaveYear; }
    public void setLeaveYear(Integer leaveYear) { this.leaveYear = leaveYear; }

    public LeaveCycle getCycleType() { return cycleType; }
    public void setCycleType(LeaveCycle cycleType) { this.cycleType = cycleType; }

    public Integer getSickAllocated() { return sickAllocated; }
    public void setSickAllocated(Integer sickAllocated) { this.sickAllocated = sickAllocated; }

    public Integer getPersonalAllocated() { return personalAllocated; }
    public void setPersonalAllocated(Integer personalAllocated) { this.personalAllocated = personalAllocated; }

    public Integer getAssignedAllocated() { return assignedAllocated; }
    public void setAssignedAllocated(Integer assignedAllocated) { this.assignedAllocated = assignedAllocated; }

    public Integer getPaidAllocated() { return paidAllocated; }
    public void setPaidAllocated(Integer paidAllocated) { this.paidAllocated = paidAllocated; }
}

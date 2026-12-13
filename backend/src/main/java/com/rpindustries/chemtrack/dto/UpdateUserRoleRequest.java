package com.rpindustries.chemtrack.dto;

import com.rpindustries.chemtrack.entity.Department;
import com.rpindustries.chemtrack.entity.JobTitle;
import com.rpindustries.chemtrack.entity.Role;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;

public class UpdateUserRoleRequest {

    @NotNull(message = "Role is required")
    private Role role;

    private Department department;
    private JobTitle jobTitle;
    private Long reportingToUserId;
    private String assignedShiftName;

    @DecimalMin(value = "0.00", message = "Base salary cannot be negative")
    private BigDecimal baseSalaryInr;

    private Boolean active;

    public Role getRole() { return role; }
    public void setRole(Role role) { this.role = role; }

    public Department getDepartment() { return department; }
    public void setDepartment(Department department) { this.department = department; }

    public JobTitle getJobTitle() { return jobTitle; }
    public void setJobTitle(JobTitle jobTitle) { this.jobTitle = jobTitle; }

    public Long getReportingToUserId() { return reportingToUserId; }
    public void setReportingToUserId(Long reportingToUserId) { this.reportingToUserId = reportingToUserId; }

    public String getAssignedShiftName() { return assignedShiftName; }
    public void setAssignedShiftName(String assignedShiftName) { this.assignedShiftName = assignedShiftName; }

    public BigDecimal getBaseSalaryInr() { return baseSalaryInr; }
    public void setBaseSalaryInr(BigDecimal baseSalaryInr) { this.baseSalaryInr = baseSalaryInr; }

    public Boolean getActive() { return active; }
    public void setActive(Boolean active) { this.active = active; }
}

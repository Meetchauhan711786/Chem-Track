package com.rpindustries.chemtrack.dto;

import com.rpindustries.chemtrack.entity.Department;
import com.rpindustries.chemtrack.entity.JobTitle;
import com.rpindustries.chemtrack.entity.Role;
import com.rpindustries.chemtrack.entity.UserAccount;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public class UserSummaryDto {
    private Long id;
    private String employeeCode;
    private String username;
    private String fullName;
    private String email;
    private Role role;
    private Department department;
    private JobTitle jobTitle;
    private String assignedShiftName;
    private Long reportingToUserId;
    private String reportingToName;
    private BigDecimal baseSalaryInr;
    private Boolean mustChangePassword;
    private Boolean active;
    private LocalDateTime createdAt;

    public static UserSummaryDto from(UserAccount u) {
        UserSummaryDto dto = new UserSummaryDto();
        dto.id = u.getId();
        dto.employeeCode = u.getEmployeeCode();
        dto.username = u.getUsername();
        dto.fullName = u.getFullName();
        dto.email = u.getEmail();
        dto.role = u.getRole();
        dto.department = u.getDepartment();
        dto.jobTitle = u.getJobTitle();
        dto.assignedShiftName = u.getAssignedShiftName();
        dto.reportingToUserId = u.getReportingToUserId();
        dto.reportingToName = u.getReportingToName();
        dto.baseSalaryInr = u.getBaseSalaryInr();
        dto.mustChangePassword = u.getMustChangePassword();
        dto.active = u.getActive();
        dto.createdAt = u.getCreatedAt();
        return dto;
    }

    public Long getId() { return id; }
    public String getEmployeeCode() { return employeeCode; }
    public String getUsername() { return username; }
    public String getFullName() { return fullName; }
    public String getEmail() { return email; }
    public Role getRole() { return role; }
    public Department getDepartment() { return department; }
    public JobTitle getJobTitle() { return jobTitle; }
    public String getAssignedShiftName() { return assignedShiftName; }
    public Long getReportingToUserId() { return reportingToUserId; }
    public String getReportingToName() { return reportingToName; }
    public BigDecimal getBaseSalaryInr() { return baseSalaryInr; }
    public Boolean getMustChangePassword() { return mustChangePassword; }
    public Boolean getActive() { return active; }
    public LocalDateTime getCreatedAt() { return createdAt; }
}

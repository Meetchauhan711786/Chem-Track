package com.rpindustries.chemtrack.dto;

import com.rpindustries.chemtrack.entity.Department;
import com.rpindustries.chemtrack.entity.JobTitle;
import com.rpindustries.chemtrack.entity.Role;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

public class CreateUserRequest {
    @NotBlank(message = "Employee code is required")
    private String employeeCode;

    @NotBlank(message = "Username is required")
    private String username;

    @NotBlank(message = "Full name is required")
    private String fullName;

    @Email(message = "Valid email is required")
    @NotBlank(message = "Email is required")
    private String email;

    @NotBlank(message = "Temporary password is required")
    @Size(min = 8, message = "Password must be at least 8 characters")
    private String password;

    @NotNull(message = "Role is required")
    private Role role;

    private Department department = Department.PRODUCTION;
    private JobTitle jobTitle = JobTitle.CHEMICAL_ENGINEER;
    private String assignedShiftName;
    private Long reportingToUserId;

    @DecimalMin(value = "0.00", message = "Base salary cannot be negative")
    private BigDecimal baseSalaryInr = new BigDecimal("30000.00");

    public String getEmployeeCode() { return employeeCode; }
    public void setEmployeeCode(String employeeCode) { this.employeeCode = employeeCode; }

    public String getUsername() { return username; }
    public void setUsername(String username) { this.username = username; }

    public String getFullName() { return fullName; }
    public void setFullName(String fullName) { this.fullName = fullName; }

    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }

    public String getPassword() { return password; }
    public void setPassword(String password) { this.password = password; }

    public Role getRole() { return role; }
    public void setRole(Role role) { this.role = role; }

    public Department getDepartment() { return department; }
    public void setDepartment(Department department) { this.department = department; }

    public JobTitle getJobTitle() { return jobTitle; }
    public void setJobTitle(JobTitle jobTitle) { this.jobTitle = jobTitle; }

    public String getAssignedShiftName() { return assignedShiftName; }
    public void setAssignedShiftName(String assignedShiftName) { this.assignedShiftName = assignedShiftName; }

    public Long getReportingToUserId() { return reportingToUserId; }
    public void setReportingToUserId(Long reportingToUserId) { this.reportingToUserId = reportingToUserId; }

    public BigDecimal getBaseSalaryInr() { return baseSalaryInr; }
    public void setBaseSalaryInr(BigDecimal baseSalaryInr) { this.baseSalaryInr = baseSalaryInr; }
}

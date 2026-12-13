package com.rpindustries.chemtrack.dto;

import java.math.BigDecimal;

public class AuthResponse {
    private String token;
    private Long userId;
    private String employeeCode;
    private String username;
    private String fullName;
    private String email;
    private String role;
    private String department;
    private String jobTitle;
    private String assignedShiftName;
    private String reportingToName;
    private BigDecimal baseSalaryInr;
    private boolean mustChangePassword;

    public AuthResponse(String token, Long userId, String employeeCode, String username,
                        String fullName, String email, String role, String department,
                        String jobTitle, String assignedShiftName, String reportingToName,
                        BigDecimal baseSalaryInr, boolean mustChangePassword) {
        this.token = token;
        this.userId = userId;
        this.employeeCode = employeeCode;
        this.username = username;
        this.fullName = fullName;
        this.email = email;
        this.role = role;
        this.department = department;
        this.jobTitle = jobTitle;
        this.assignedShiftName = assignedShiftName;
        this.reportingToName = reportingToName;
        this.baseSalaryInr = baseSalaryInr;
        this.mustChangePassword = mustChangePassword;
    }

    public String getToken() { return token; }
    public Long getUserId() { return userId; }
    public String getEmployeeCode() { return employeeCode; }
    public String getUsername() { return username; }
    public String getFullName() { return fullName; }
    public String getEmail() { return email; }
    public String getRole() { return role; }
    public String getDepartment() { return department; }
    public String getJobTitle() { return jobTitle; }
    public String getAssignedShiftName() { return assignedShiftName; }
    public String getReportingToName() { return reportingToName; }
    public BigDecimal getBaseSalaryInr() { return baseSalaryInr; }
    public boolean isMustChangePassword() { return mustChangePassword; }
}

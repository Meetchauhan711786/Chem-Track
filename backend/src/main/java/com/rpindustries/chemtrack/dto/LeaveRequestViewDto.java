package com.rpindustries.chemtrack.dto;

import com.rpindustries.chemtrack.entity.LeaveRequest;
import com.rpindustries.chemtrack.entity.LeaveStatus;
import com.rpindustries.chemtrack.entity.LeaveType;
import com.rpindustries.chemtrack.entity.Role;

import java.time.LocalDate;
import java.time.LocalDateTime;

public class LeaveRequestViewDto {
    private Long id;
    private String requestCode;
    private Long userId;
    private String username;
    private String fullName;
    private Role userRole;
    private LeaveType leaveType;
    private LocalDate startDate;
    private LocalDate endDate;
    private Integer daysCount;
    private String reason;
    private boolean reasonVisible;
    private Long approverUserId;
    private String approverName;
    private String shiftName;
    private LeaveStatus status;
    private String reviewedByUsername;
    private String reviewRemarks;
    private LocalDateTime createdAt;
    private LocalDateTime reviewedAt;

    public static LeaveRequestViewDto from(LeaveRequest req, boolean showReason) {
        LeaveRequestViewDto dto = new LeaveRequestViewDto();
        dto.id = req.getId();
        dto.requestCode = req.getRequestCode();
        dto.userId = req.getUserId();
        dto.username = req.getUsername();
        dto.fullName = req.getFullName();
        dto.userRole = req.getUserRole();
        dto.leaveType = req.getLeaveType();
        dto.startDate = req.getStartDate();
        dto.endDate = req.getEndDate();
        dto.daysCount = req.getDaysCount();
        dto.reasonVisible = showReason;
        dto.reason = showReason ? req.getReason() : "Confidential (Visible to Direct Supervisor / Manager only)";
        dto.approverUserId = req.getApproverUserId();
        dto.approverName = req.getApproverName();
        dto.shiftName = req.getShiftName();
        dto.status = req.getStatus();
        dto.reviewedByUsername = req.getReviewedByUsername();
        dto.reviewRemarks = req.getReviewRemarks();
        dto.createdAt = req.getCreatedAt();
        dto.reviewedAt = req.getReviewedAt();
        return dto;
    }

    public Long getId() { return id; }
    public String getRequestCode() { return requestCode; }
    public Long getUserId() { return userId; }
    public String getUsername() { return username; }
    public String getFullName() { return fullName; }
    public Role getUserRole() { return userRole; }
    public LeaveType getLeaveType() { return leaveType; }
    public LocalDate getStartDate() { return startDate; }
    public LocalDate getEndDate() { return endDate; }
    public Integer getDaysCount() { return daysCount; }
    public String getReason() { return reason; }
    public boolean isReasonVisible() { return reasonVisible; }
    public Long getApproverUserId() { return approverUserId; }
    public String getApproverName() { return approverName; }
    public String getShiftName() { return shiftName; }
    public LeaveStatus getStatus() { return status; }
    public String getReviewedByUsername() { return reviewedByUsername; }
    public String getReviewRemarks() { return reviewRemarks; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public LocalDateTime getReviewedAt() { return reviewedAt; }
}

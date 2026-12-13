package com.rpindustries.chemtrack.dto;

import com.rpindustries.chemtrack.entity.CoverageStatus;
import com.rpindustries.chemtrack.entity.Role;
import com.rpindustries.chemtrack.entity.ShiftCoverageNotice;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.time.LocalDate;
import java.time.LocalDateTime;

public class ShiftCoverageDto {

    public static class CreateAbsenceRequest {
        @NotBlank(message = "Shift name is required")
        private String shiftName;

        @NotNull(message = "Absence date is required")
        private LocalDate absenceDate;

        @NotBlank(message = "Reason is required (kept confidential to your supervisor/manager)")
        private String reason;

        public String getShiftName() { return shiftName; }
        public void setShiftName(String shiftName) { this.shiftName = shiftName; }

        public LocalDate getAbsenceDate() { return absenceDate; }
        public void setAbsenceDate(LocalDate absenceDate) { this.absenceDate = absenceDate; }

        public String getReason() { return reason; }
        public void setReason(String reason) { this.reason = reason; }
    }

    public static class AssignReplacementRequest {
        private Long coveringUserId;

        public Long getCoveringUserId() { return coveringUserId; }
        public void setCoveringUserId(Long coveringUserId) { this.coveringUserId = coveringUserId; }
    }

    public static class CoverageView {
        private Long id;
        private String noticeCode;
        private Long absentUserId;
        private String absentUsername;
        private String absentFullName;
        private Role absentUserRole;
        private String shiftName;
        private LocalDate absenceDate;
        private String reason;
        private boolean reasonVisible;
        private CoverageStatus status;
        private String coveringUsername;
        private String coveringFullName;
        private String assignedByUsername;
        private LocalDateTime createdAt;

        public static CoverageView from(ShiftCoverageNotice n, boolean showReason) {
            CoverageView v = new CoverageView();
            v.id = n.getId();
            v.noticeCode = n.getNoticeCode();
            v.absentUserId = n.getAbsentUserId();
            v.absentUsername = n.getAbsentUsername();
            v.absentFullName = n.getAbsentFullName();
            v.absentUserRole = n.getAbsentUserRole();
            v.shiftName = n.getShiftName();
            v.absenceDate = n.getAbsenceDate();
            v.reasonVisible = showReason;
            v.reason = showReason ? n.getPrivateReason() : "Confidential (Supervisor/Manager only)";
            v.status = n.getStatus();
            v.coveringUsername = n.getCoveringUsername();
            v.coveringFullName = n.getCoveringFullName();
            v.assignedByUsername = n.getAssignedByUsername();
            v.createdAt = n.getCreatedAt();
            return v;
        }

        public Long getId() { return id; }
        public String getNoticeCode() { return noticeCode; }
        public Long getAbsentUserId() { return absentUserId; }
        public String getAbsentUsername() { return absentUsername; }
        public String getAbsentFullName() { return absentFullName; }
        public Role getAbsentUserRole() { return absentUserRole; }
        public String getShiftName() { return shiftName; }
        public LocalDate getAbsenceDate() { return absenceDate; }
        public String getReason() { return reason; }
        public boolean isReasonVisible() { return reasonVisible; }
        public CoverageStatus getStatus() { return status; }
        public String getCoveringUsername() { return coveringUsername; }
        public String getCoveringFullName() { return coveringFullName; }
        public String getAssignedByUsername() { return assignedByUsername; }
        public LocalDateTime getCreatedAt() { return createdAt; }
    }
}

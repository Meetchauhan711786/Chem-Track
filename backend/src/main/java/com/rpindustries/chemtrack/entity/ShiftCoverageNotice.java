package com.rpindustries.chemtrack.entity;

import jakarta.persistence.*;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(name = "shift_coverage_notices")
public class ShiftCoverageNotice {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "notice_code", nullable = false, unique = true, length = 30)
    private String noticeCode;

    @Column(name = "absent_user_id", nullable = false)
    private Long absentUserId;

    @Column(name = "absent_username", nullable = false, length = 60)
    private String absentUsername;

    @Column(name = "absent_full_name", nullable = false, length = 120)
    private String absentFullName;

    @Enumerated(EnumType.STRING)
    @Column(name = "absent_user_role", nullable = false, columnDefinition = "VARCHAR(30)")
    private Role absentUserRole;

    @Column(name = "supervisor_user_id")
    private Long supervisorUserId;

    @Column(name = "shift_name", nullable = false, length = 80)
    private String shiftName;

    @Column(name = "absence_date", nullable = false)
    private LocalDate absenceDate;

    @Column(name = "private_reason", length = 300)
    private String privateReason;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, columnDefinition = "VARCHAR(30)")
    private CoverageStatus status = CoverageStatus.NEEDS_COVER;

    @Column(name = "covering_user_id")
    private Long coveringUserId;

    @Column(name = "covering_username", length = 60)
    private String coveringUsername;

    @Column(name = "covering_full_name", length = 120)
    private String coveringFullName;

    @Column(name = "assigned_by_username", length = 60)
    private String assignedByUsername;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt = LocalDateTime.now();

    @Column(name = "covered_at")
    private LocalDateTime coveredAt;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getNoticeCode() { return noticeCode; }
    public void setNoticeCode(String noticeCode) { this.noticeCode = noticeCode; }

    public Long getAbsentUserId() { return absentUserId; }
    public void setAbsentUserId(Long absentUserId) { this.absentUserId = absentUserId; }

    public String getAbsentUsername() { return absentUsername; }
    public void setAbsentUsername(String absentUsername) { this.absentUsername = absentUsername; }

    public String getAbsentFullName() { return absentFullName; }
    public void setAbsentFullName(String absentFullName) { this.absentFullName = absentFullName; }

    public Role getAbsentUserRole() { return absentUserRole; }
    public void setAbsentUserRole(Role absentUserRole) { this.absentUserRole = absentUserRole; }

    public Long getSupervisorUserId() { return supervisorUserId; }
    public void setSupervisorUserId(Long supervisorUserId) { this.supervisorUserId = supervisorUserId; }

    public String getShiftName() { return shiftName; }
    public void setShiftName(String shiftName) { this.shiftName = shiftName; }

    public LocalDate getAbsenceDate() { return absenceDate; }
    public void setAbsenceDate(LocalDate absenceDate) { this.absenceDate = absenceDate; }

    public String getPrivateReason() { return privateReason; }
    public void setPrivateReason(String privateReason) { this.privateReason = privateReason; }

    public CoverageStatus getStatus() { return status; }
    public void setStatus(CoverageStatus status) { this.status = status; }

    public Long getCoveringUserId() { return coveringUserId; }
    public void setCoveringUserId(Long coveringUserId) { this.coveringUserId = coveringUserId; }

    public String getCoveringUsername() { return coveringUsername; }
    public void setCoveringUsername(String coveringUsername) { this.coveringUsername = coveringUsername; }

    public String getCoveringFullName() { return coveringFullName; }
    public void setCoveringFullName(String coveringFullName) { this.coveringFullName = coveringFullName; }

    public String getAssignedByUsername() { return assignedByUsername; }
    public void setAssignedByUsername(String assignedByUsername) { this.assignedByUsername = assignedByUsername; }

    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }

    public LocalDateTime getCoveredAt() { return coveredAt; }
    public void setCoveredAt(LocalDateTime coveredAt) { this.coveredAt = coveredAt; }
}

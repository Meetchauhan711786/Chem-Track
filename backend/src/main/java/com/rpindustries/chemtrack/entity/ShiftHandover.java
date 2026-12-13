package com.rpindustries.chemtrack.entity;

import jakarta.persistence.*;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(name = "shift_handovers")
public class ShiftHandover {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "shift_name", nullable = false, length = 80)
    private String shiftName;

    @Enumerated(EnumType.STRING)
    @Column(name = "shift_type", nullable = false, columnDefinition = "VARCHAR(30)")
    private ShiftType shiftType = ShiftType.MORNING;

    @Column(name = "shift_date", nullable = false)
    private LocalDate shiftDate = LocalDate.now();

    @Column(name = "supervisor_name", length = 100)
    private String supervisorName;

    @Column(name = "batches_processed", length = 250)
    private String batchesProcessed;

    @Column(name = "work_summary", nullable = false, length = 500)
    private String workSummary;

    @Column(name = "handover_notes", length = 400)
    private String handoverNotes;

    @Column(name = "logged_by_username", nullable = false, length = 60)
    private String loggedByUsername;

    @Enumerated(EnumType.STRING)
    @Column(name = "logged_by_role", nullable = false, columnDefinition = "VARCHAR(30)")
    private Role loggedByRole;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt = LocalDateTime.now();

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getShiftName() { return shiftName; }
    public void setShiftName(String shiftName) { this.shiftName = shiftName; }

    public ShiftType getShiftType() { return shiftType; }
    public void setShiftType(ShiftType shiftType) { this.shiftType = shiftType; }

    public LocalDate getShiftDate() { return shiftDate; }
    public void setShiftDate(LocalDate shiftDate) { this.shiftDate = shiftDate; }

    public String getSupervisorName() { return supervisorName; }
    public void setSupervisorName(String supervisorName) { this.supervisorName = supervisorName; }

    public String getBatchesProcessed() { return batchesProcessed; }
    public void setBatchesProcessed(String batchesProcessed) { this.batchesProcessed = batchesProcessed; }

    public String getWorkSummary() { return workSummary; }
    public void setWorkSummary(String workSummary) { this.workSummary = workSummary; }

    public String getHandoverNotes() { return handoverNotes; }
    public void setHandoverNotes(String handoverNotes) { this.handoverNotes = handoverNotes; }

    public String getLoggedByUsername() { return loggedByUsername; }
    public void setLoggedByUsername(String loggedByUsername) { this.loggedByUsername = loggedByUsername; }

    public Role getLoggedByRole() { return loggedByRole; }
    public void setLoggedByRole(Role loggedByRole) { this.loggedByRole = loggedByRole; }

    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
}

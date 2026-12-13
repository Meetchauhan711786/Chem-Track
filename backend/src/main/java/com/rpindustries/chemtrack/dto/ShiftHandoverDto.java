package com.rpindustries.chemtrack.dto;

import com.rpindustries.chemtrack.entity.ShiftType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public class ShiftHandoverDto {

    @NotBlank(message = "Shift name is required")
    private String shiftName;

    @NotNull(message = "Shift type is required")
    private ShiftType shiftType;

    private String supervisorName;
    private String batchesProcessed;

    @NotBlank(message = "Work summary is required")
    private String workSummary;

    private String handoverNotes;

    public String getShiftName() { return shiftName; }
    public void setShiftName(String shiftName) { this.shiftName = shiftName; }

    public ShiftType getShiftType() { return shiftType; }
    public void setShiftType(ShiftType shiftType) { this.shiftType = shiftType; }

    public String getSupervisorName() { return supervisorName; }
    public void setSupervisorName(String supervisorName) { this.supervisorName = supervisorName; }

    public String getBatchesProcessed() { return batchesProcessed; }
    public void setBatchesProcessed(String batchesProcessed) { this.batchesProcessed = batchesProcessed; }

    public String getWorkSummary() { return workSummary; }
    public void setWorkSummary(String workSummary) { this.workSummary = workSummary; }

    public String getHandoverNotes() { return handoverNotes; }
    public void setHandoverNotes(String handoverNotes) { this.handoverNotes = handoverNotes; }
}

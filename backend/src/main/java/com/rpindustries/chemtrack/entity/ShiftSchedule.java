package com.rpindustries.chemtrack.entity;

import com.fasterxml.jackson.annotation.JsonManagedReference;
import jakarta.persistence.*;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "shift_schedules")
public class ShiftSchedule {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "unit_name", nullable = false, length = 100)
    private String unitName;

    @Enumerated(EnumType.STRING)
    @Column(name = "shift_type", nullable = false, columnDefinition = "VARCHAR(30)")
    private ShiftType shiftType = ShiftType.MORNING;

    @Column(name = "shift_name", nullable = false, length = 100)
    private String shiftName;

    @Column(name = "time_range", nullable = false, length = 60)
    private String timeRange;

    @Column(name = "accent_color", nullable = false, length = 20)
    private String accentColor = "blue";

    @Column(name = "supervisor_name", nullable = false, length = 100)
    private String supervisorName;

    @Column(name = "assigned_operators_count", nullable = false)
    private Integer assignedOperatorsCount = 0;

    @OneToMany(mappedBy = "shiftSchedule", cascade = CascadeType.ALL, fetch = FetchType.EAGER)
    @JsonManagedReference
    private List<Operator> operators = new ArrayList<>();

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getUnitName() { return unitName; }
    public void setUnitName(String unitName) { this.unitName = unitName; }

    public ShiftType getShiftType() { return shiftType; }
    public void setShiftType(ShiftType shiftType) { this.shiftType = shiftType; }

    public String getShiftName() { return shiftName; }
    public void setShiftName(String shiftName) { this.shiftName = shiftName; }

    public String getTimeRange() { return timeRange; }
    public void setTimeRange(String timeRange) { this.timeRange = timeRange; }

    public String getAccentColor() { return accentColor; }
    public void setAccentColor(String accentColor) { this.accentColor = accentColor; }

    public String getSupervisorName() { return supervisorName; }
    public void setSupervisorName(String supervisorName) { this.supervisorName = supervisorName; }

    public Integer getAssignedOperatorsCount() { return assignedOperatorsCount; }
    public void setAssignedOperatorsCount(Integer assignedOperatorsCount) { this.assignedOperatorsCount = assignedOperatorsCount; }

    public List<Operator> getOperators() { return operators; }
    public void setOperators(List<Operator> operators) { this.operators = operators; }
}

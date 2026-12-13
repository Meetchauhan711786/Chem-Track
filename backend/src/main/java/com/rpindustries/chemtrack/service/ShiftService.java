package com.rpindustries.chemtrack.service;

import com.rpindustries.chemtrack.dto.AdminMasterDtos;
import com.rpindustries.chemtrack.dto.ShiftCoverageDto;
import com.rpindustries.chemtrack.dto.ShiftHandoverDto;
import com.rpindustries.chemtrack.entity.*;
import com.rpindustries.chemtrack.exception.ResourceNotFoundException;
import com.rpindustries.chemtrack.repository.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;

@Service
public class ShiftService {

    private final ShiftScheduleRepository shiftRepository;
    private final OperatorRepository operatorRepository;
    private final PlantHolidayRepository holidayRepository;
    private final AttendanceRecordRepository attendanceRepository;
    private final ShiftHandoverRepository handoverRepository;
    private final ShiftCoverageNoticeRepository coverageRepository;
    private final UserAccountRepository userRepository;
    private final AuditService auditService;

    public ShiftService(ShiftScheduleRepository shiftRepository,
                        OperatorRepository operatorRepository,
                        PlantHolidayRepository holidayRepository,
                        AttendanceRecordRepository attendanceRepository,
                        ShiftHandoverRepository handoverRepository,
                        ShiftCoverageNoticeRepository coverageRepository,
                        UserAccountRepository userRepository,
                        AuditService auditService) {
        this.shiftRepository = shiftRepository;
        this.operatorRepository = operatorRepository;
        this.holidayRepository = holidayRepository;
        this.attendanceRepository = attendanceRepository;
        this.handoverRepository = handoverRepository;
        this.coverageRepository = coverageRepository;
        this.userRepository = userRepository;
        this.auditService = auditService;
    }

    public List<ShiftSchedule> getAllShifts() {
        return shiftRepository.findAll();
    }

    public List<Map<String, Object>> getShiftsWithRosterHierarchy() {
        List<ShiftSchedule> shifts = shiftRepository.findAll();
        List<UserAccount> allUsers = userRepository.findAll();

        List<Map<String, Object>> result = new ArrayList<>();
        for (ShiftSchedule shift : shifts) {
            List<UserAccount> shiftStaff = allUsers.stream()
                    .filter(u -> shift.getShiftName().equalsIgnoreCase(u.getAssignedShiftName()))
                    .toList();

            List<Map<String, Object>> staffSummary = shiftStaff.stream().map(u -> {
                Map<String, Object> m = new LinkedHashMap<>();
                m.put("userId", u.getId());
                m.put("employeeCode", u.getEmployeeCode());
                m.put("fullName", u.getFullName());
                m.put("username", u.getUsername());
                m.put("role", u.getRole().name());
                m.put("department", u.getDepartment());
                m.put("reportingToName", u.getReportingToName() != null ? u.getReportingToName() : "Plant Manager");
                return m;
            }).toList();

            Map<String, Object> item = new LinkedHashMap<>();
            item.put("id", shift.getId());
            item.put("unitName", shift.getUnitName());
            item.put("shiftType", shift.getShiftType());
            item.put("shiftName", shift.getShiftName());
            item.put("timeRange", shift.getTimeRange());
            item.put("accentColor", shift.getAccentColor());
            item.put("supervisorName", shift.getSupervisorName());
            item.put("assignedOperatorsCount", shift.getAssignedOperatorsCount());
            item.put("assignedStaff", staffSummary);
            result.add(item);
        }
        return result;
    }

    @Transactional
    public ShiftSchedule createShift(AdminMasterDtos.CreateShiftRequest req) {
        ShiftSchedule shift = new ShiftSchedule();
        shift.setUnitName(req.getUnitName() != null && !req.getUnitName().isBlank()
                ? req.getUnitName() : "Plant Floor Roster - Panoli Unit");
        shift.setShiftType(req.getShiftType());
        shift.setShiftName(req.getShiftName().trim().toUpperCase());
        shift.setTimeRange(req.getTimeRange().trim());
        shift.setAccentColor(req.getAccentColor() != null ? req.getAccentColor() : "blue");
        shift.setSupervisorName(req.getSupervisorName().trim());
        shift.setAssignedOperatorsCount(req.getAssignedOperatorsCount() != null ? req.getAssignedOperatorsCount() : 0);

        ShiftSchedule saved = shiftRepository.save(shift);
        auditService.log(AuditAction.CREATE_SHIFT, "ShiftSchedule", saved.getShiftName(),
                "Created " + saved.getShiftType() + " shift (" + saved.getTimeRange() + ")");
        return saved;
    }

    @Transactional
    public Operator assignOperator(Long shiftId, Operator operator) {
        ShiftSchedule shift = shiftRepository.findById(shiftId)
                .orElseThrow(() -> new ResourceNotFoundException("Shift not found: " + shiftId));
        operator.setShiftSchedule(shift);
        Operator saved = operatorRepository.save(operator);
        shift.setAssignedOperatorsCount(shift.getAssignedOperatorsCount() + 1);
        shiftRepository.save(shift);
        auditService.log(AuditAction.ASSIGN_OPERATOR, "ShiftSchedule", shift.getShiftName(),
                "Assigned operator " + saved.getFullName() + " to " + shift.getShiftName());
        return saved;
    }

    @Transactional
    public ShiftCoverageDto.CoverageView reportAbsence(String username, ShiftCoverageDto.CreateAbsenceRequest req) {
        UserAccount user = userRepoOrThrow(username);

        ShiftCoverageNotice notice = new ShiftCoverageNotice();
        notice.setNoticeCode("COV-" + UUID.randomUUID().toString().substring(0, 6).toUpperCase());
        notice.setAbsentUserId(user.getId());
        notice.setAbsentUsername(user.getUsername());
        notice.setAbsentFullName(user.getFullName());
        notice.setAbsentUserRole(user.getRole());
        notice.setSupervisorUserId(user.getReportingToUserId());
        notice.setShiftName(req.getShiftName().trim());
        notice.setAbsenceDate(req.getAbsenceDate());
        notice.setPrivateReason(req.getReason().trim());
        notice.setStatus(CoverageStatus.NEEDS_COVER);

        ShiftCoverageNotice saved = coverageRepository.save(notice);
        auditService.log(AuditAction.REPORT_ABSENCE, "ShiftCoverageNotice", saved.getNoticeCode(),
                "Reported shift absence for " + saved.getShiftName() + " on " + saved.getAbsenceDate());
        return ShiftCoverageDto.CoverageView.from(saved, true);
    }

    public List<ShiftCoverageDto.CoverageView> getShiftCoverages(String viewerUsername) {
        UserAccount viewer = userRepoOrThrow(viewerUsername);
        return coverageRepository.findAllByOrderByAbsenceDateAscCreatedAtDesc().stream()
                .map(n -> ShiftCoverageDto.CoverageView.from(n, canViewAbsenceReason(viewer, n)))
                .toList();
    }

    @Transactional
    public ShiftCoverageDto.CoverageView coverShift(Long noticeId, String actorUsername, Long replacementUserId) {
        UserAccount actor = userRepoOrThrow(actorUsername);
        ShiftCoverageNotice notice = coverageRepository.findById(noticeId)
                .orElseThrow(() -> new ResourceNotFoundException("Coverage notice not found: " + noticeId));

        if (notice.getStatus() != CoverageStatus.NEEDS_COVER) {
            throw new IllegalStateException("This shift notice is already " + notice.getStatus() + ".");
        }

        UserAccount coveringUser;
        if (replacementUserId != null && !replacementUserId.equals(actor.getId())) {

            boolean isSupervisor = actor.getRole() == Role.EMPLOYEE && actor.getId().equals(notice.getSupervisorUserId());
            if (actor.getRole() != Role.ADMIN && actor.getRole() != Role.MANAGER && !isSupervisor) {
                throw new IllegalStateException("Only a Manager, Admin, or direct Supervisor can assign someone else.");
            }
            coveringUser = userRepository.findById(replacementUserId)
                    .orElseThrow(() -> new ResourceNotFoundException("Replacement user not found: " + replacementUserId));
        } else {

            if (actor.getId().equals(notice.getAbsentUserId())) {
                throw new IllegalStateException("You cannot cover your own absence notice.");
            }
            coveringUser = actor;
        }

        notice.setStatus(CoverageStatus.COVERED);
        notice.setCoveringUserId(coveringUser.getId());
        notice.setCoveringUsername(coveringUser.getUsername());
        notice.setCoveringFullName(coveringUser.getFullName());
        notice.setAssignedByUsername(actor.getUsername());
        notice.setCoveredAt(LocalDateTime.now());

        ShiftCoverageNotice saved = coverageRepository.save(notice);
        auditService.log(AuditAction.ASSIGN_SHIFT_COVERAGE, "ShiftCoverageNotice", saved.getNoticeCode(),
                coveringUser.getFullName() + " assigned to cover " + saved.getAbsentFullName() + " on " + saved.getShiftName());
        return ShiftCoverageDto.CoverageView.from(saved, canViewAbsenceReason(actor, saved));
    }

    public List<Map<String, Object>> getStaffListForCoverage() {
        return userRepository.findAll().stream()
                .filter(u -> Boolean.TRUE.equals(u.getActive()))
                .map(u -> {
                    Map<String, Object> m = new LinkedHashMap<>();
                    m.put("userId", u.getId());
                    m.put("fullName", u.getFullName());
                    m.put("username", u.getUsername());
                    m.put("role", u.getRole().name());
                    m.put("assignedShiftName", u.getAssignedShiftName());
                    return m;
                }).toList();
    }

    public List<ShiftHandover> getShiftHandovers() {
        return handoverRepository.findAllByOrderByCreatedAtDesc();
    }

    @Transactional
    public ShiftHandover logShiftHandover(ShiftHandoverDto dto, String username, Role role) {
        ShiftHandover log = new ShiftHandover();
        log.setShiftName(dto.getShiftName().trim());
        log.setShiftType(dto.getShiftType());
        log.setShiftDate(LocalDate.now());
        log.setSupervisorName(dto.getSupervisorName());
        log.setBatchesProcessed(dto.getBatchesProcessed());
        log.setWorkSummary(dto.getWorkSummary().trim());
        log.setHandoverNotes(dto.getHandoverNotes());
        log.setLoggedByUsername(username);
        log.setLoggedByRole(role);
        log.setCreatedAt(LocalDateTime.now());

        ShiftHandover saved = handoverRepository.save(log);
        auditService.log(AuditAction.LOG_SHIFT_HANDOVER, "ShiftHandover", saved.getShiftName(),
                "Logged shift activity: " + saved.getWorkSummary());
        return saved;
    }

    public List<PlantHoliday> getAllHolidays() {
        return holidayRepository.findAllByOrderByHolidayDateAsc();
    }

    @Transactional
    public PlantHoliday createHoliday(AdminMasterDtos.CreateHolidayRequest req, String creatorUsername) {
        PlantHoliday holiday = new PlantHoliday();
        holiday.setHolidayDate(req.getHolidayDate());
        holiday.setTitle(req.getTitle().trim());
        holiday.setHolidayType(req.getHolidayType());
        holiday.setDescription(req.getDescription() != null ? req.getDescription().trim() : null);
        holiday.setCreatedByUsername(creatorUsername);
        PlantHoliday saved = holidayRepository.save(holiday);
        auditService.log(AuditAction.CREATE_HOLIDAY, "PlantHoliday", saved.getHolidayDate().toString(),
                "Scheduled holiday: " + saved.getTitle() + " (" + saved.getHolidayType() + ")");
        return saved;
    }

    @Transactional
    public void deleteHoliday(Long id) {
        PlantHoliday holiday = holidayRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Holiday not found: " + id));
        holidayRepository.delete(holiday);
        auditService.log(AuditAction.DELETE_HOLIDAY, "PlantHoliday", holiday.getHolidayDate().toString(),
                "Removed holiday: " + holiday.getTitle());
    }

    @Transactional
    public AttendanceRecord punchIn(String username, String shiftName, String notes) {
        UserAccount user = userRepoOrThrow(username);

        attendanceRepository.findFirstByUserIdAndStatusOrderByPunchInTimeDesc(user.getId(), AttendanceStatus.ON_DUTY)
                .ifPresent(active -> {
                    throw new IllegalStateException("You are already punched in since " + active.getPunchInTime() + ". Please punch out first.");
                });

        String resolvedShift = (shiftName != null && !shiftName.isBlank())
                ? shiftName
                : (user.getAssignedShiftName() != null ? user.getAssignedShiftName() : "MORNING SHIFT");

        AttendanceRecord rec = new AttendanceRecord();
        rec.setUserId(user.getId());
        rec.setUsername(user.getUsername());
        rec.setFullName(user.getFullName());
        rec.setRole(user.getRole());
        rec.setShiftName(resolvedShift);
        rec.setWorkDate(LocalDate.now());
        rec.setPunchInTime(LocalDateTime.now());
        rec.setStatus(AttendanceStatus.ON_DUTY);
        rec.setNotes(notes);

        AttendanceRecord saved = attendanceRepository.save(rec);
        auditService.log(AuditAction.PUNCH_IN, "AttendanceRecord", user.getEmployeeCode(),
                "Punched in for " + rec.getShiftName());
        return saved;
    }

    @Transactional
    public AttendanceRecord punchOut(String username, String notes) {
        UserAccount user = userRepoOrThrow(username);

        AttendanceRecord active = attendanceRepository
                .findFirstByUserIdAndStatusOrderByPunchInTimeDesc(user.getId(), AttendanceStatus.ON_DUTY)
                .orElseThrow(() -> new IllegalStateException("No active Punch-In session found. Please punch in first."));

        LocalDateTime now = LocalDateTime.now();
        active.setPunchOutTime(now);
        long minutes = Math.max(1L, Duration.between(active.getPunchInTime(), now).toMinutes());
        active.setWorkedMinutes(minutes);
        active.setStatus(AttendanceStatus.COMPLETED);
        if (notes != null && !notes.isBlank()) {
            active.setNotes(notes);
        }

        AttendanceRecord saved = attendanceRepository.save(active);
        auditService.log(AuditAction.PUNCH_OUT, "AttendanceRecord", user.getEmployeeCode(),
                "Punched out after " + minutes + " mins");
        return saved;
    }

    public List<AttendanceRecord> getAttendanceForUser(String username) {
        UserAccount user = userRepoOrThrow(username);

        if (user.getRole() == Role.ADMIN || user.getRole() == Role.MANAGER) {
            return attendanceRepository.findAllByOrderByPunchInTimeDesc();
        }
        if (user.getRole() == Role.EMPLOYEE) {
            List<Long> visibleIds = new ArrayList<>();
            visibleIds.add(user.getId());
            userRepository.findByReportingToUserId(user.getId())
                    .forEach(w -> visibleIds.add(w.getId()));
            return attendanceRepository.findByUserIdInOrderByPunchInTimeDesc(visibleIds);
        }
        return attendanceRepository.findByUsernameOrderByPunchInTimeDesc(username);
    }

    private UserAccount userRepoOrThrow(String username) {
        return userRepository.findByUsername(username)
                .orElseThrow(() -> new ResourceNotFoundException("User not found: " + username));
    }

    private boolean canViewAbsenceReason(UserAccount viewer, ShiftCoverageNotice n) {
        if (viewer.getRole() == Role.ADMIN || viewer.getRole() == Role.MANAGER) return true;
        if (viewer.getId().equals(n.getAbsentUserId())) return true;
        return viewer.getId().equals(n.getSupervisorUserId());
    }
}

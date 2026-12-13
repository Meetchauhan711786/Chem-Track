package com.rpindustries.chemtrack.controller;

import com.rpindustries.chemtrack.dto.AdminMasterDtos;
import com.rpindustries.chemtrack.dto.ShiftCoverageDto;
import com.rpindustries.chemtrack.dto.ShiftHandoverDto;
import com.rpindustries.chemtrack.entity.*;
import com.rpindustries.chemtrack.service.ShiftService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1")
public class ShiftController {

    private final ShiftService shiftService;

    public ShiftController(ShiftService shiftService) {
        this.shiftService = shiftService;
    }

    @GetMapping("/shifts")
    public ResponseEntity<List<ShiftSchedule>> listShifts() {
        return ResponseEntity.ok(shiftService.getAllShifts());
    }

    @GetMapping("/shifts/roster")
    public ResponseEntity<List<Map<String, Object>>> getRosterWithHierarchy() {
        return ResponseEntity.ok(shiftService.getShiftsWithRosterHierarchy());
    }

    @PostMapping("/shifts")
    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER')")
    public ResponseEntity<ShiftSchedule> createShift(@Valid @RequestBody AdminMasterDtos.CreateShiftRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(shiftService.createShift(request));
    }

    @GetMapping("/shifts/coverage")
    public ResponseEntity<List<ShiftCoverageDto.CoverageView>> listShiftCoverages(Authentication auth) {
        return ResponseEntity.ok(shiftService.getShiftCoverages(auth.getName()));
    }

    @GetMapping("/shifts/coverage/staff")
    public ResponseEntity<List<Map<String, Object>>> listStaffForCoverage() {
        return ResponseEntity.ok(shiftService.getStaffListForCoverage());
    }

    @PostMapping("/shifts/coverage")
    public ResponseEntity<ShiftCoverageDto.CoverageView> reportAbsence(
            @Valid @RequestBody ShiftCoverageDto.CreateAbsenceRequest request,
            Authentication auth) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(shiftService.reportAbsence(auth.getName(), request));
    }

    @PostMapping("/shifts/coverage/{id}/cover")
    public ResponseEntity<ShiftCoverageDto.CoverageView> coverShift(
            @PathVariable Long id,
            @RequestBody(required = false) ShiftCoverageDto.AssignReplacementRequest request,
            Authentication auth) {
        Long replacementUserId = request != null ? request.getCoveringUserId() : null;
        return ResponseEntity.ok(shiftService.coverShift(id, auth.getName(), replacementUserId));
    }

    @GetMapping("/shifts/handovers")
    public ResponseEntity<List<ShiftHandover>> listShiftHandovers() {
        return ResponseEntity.ok(shiftService.getShiftHandovers());
    }

    @PostMapping("/shifts/handovers")
    public ResponseEntity<ShiftHandover> logHandover(@Valid @RequestBody ShiftHandoverDto dto, Authentication auth) {
        Role role = extractRole(auth);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(shiftService.logShiftHandover(dto, auth.getName(), role));
    }

    @GetMapping("/holidays")
    public ResponseEntity<List<PlantHoliday>> listHolidays() {
        return ResponseEntity.ok(shiftService.getAllHolidays());
    }

    @PostMapping("/holidays")
    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER')")
    public ResponseEntity<PlantHoliday> createHoliday(@Valid @RequestBody AdminMasterDtos.CreateHolidayRequest request,
                                                      Authentication auth) {
        return ResponseEntity.status(HttpStatus.CREATED).body(shiftService.createHoliday(request, auth.getName()));
    }

    @DeleteMapping("/holidays/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER')")
    public ResponseEntity<Void> deleteHoliday(@PathVariable Long id) {
        shiftService.deleteHoliday(id);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/attendance")
    public ResponseEntity<List<AttendanceRecord>> listAttendance(Authentication auth) {
        return ResponseEntity.ok(shiftService.getAttendanceForUser(auth.getName()));
    }

    @PostMapping("/attendance/punch-in")
    public ResponseEntity<AttendanceRecord> punchIn(@RequestBody(required = false) Map<String, String> payload,
                                                    Authentication auth) {
        String shiftName = payload != null ? payload.get("shiftName") : null;
        String notes = payload != null ? payload.get("notes") : null;
        return ResponseEntity.status(HttpStatus.CREATED).body(shiftService.punchIn(auth.getName(), shiftName, notes));
    }

    @PostMapping("/attendance/punch-out")
    public ResponseEntity<AttendanceRecord> punchOut(@RequestBody(required = false) Map<String, String> payload,
                                                     Authentication auth) {
        String notes = payload != null ? payload.get("notes") : null;
        return ResponseEntity.ok(shiftService.punchOut(auth.getName(), notes));
    }

    private Role extractRole(Authentication auth) {
        String name = auth.getAuthorities().stream()
                .findFirst().map(a -> a.getAuthority().replace("ROLE_", "")).orElse("USER");
        return Role.valueOf(name);
    }
}

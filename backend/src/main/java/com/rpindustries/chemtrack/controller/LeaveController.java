package com.rpindustries.chemtrack.controller;

import com.rpindustries.chemtrack.dto.LeaveBalanceUpdateDto;
import com.rpindustries.chemtrack.dto.LeaveRequestDto;
import com.rpindustries.chemtrack.dto.LeaveRequestViewDto;
import com.rpindustries.chemtrack.dto.ProcurementReviewDto;
import com.rpindustries.chemtrack.entity.LeaveBalance;
import com.rpindustries.chemtrack.service.LeaveService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1")
public class LeaveController {

    private final LeaveService leaveService;

    public LeaveController(LeaveService leaveService) {
        this.leaveService = leaveService;
    }

    @GetMapping("/leaves/balance")
    public ResponseEntity<LeaveBalance> getMyLeaveBalance(@RequestParam(required = false) Integer year,
                                                          Authentication auth) {
        return ResponseEntity.ok(leaveService.getMyLeaveBalance(auth.getName(), year));
    }

    @GetMapping("/leaves/balances")
    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER')")
    public ResponseEntity<List<LeaveBalance>> getAllBalances(@RequestParam(required = false) Integer year) {
        return ResponseEntity.ok(leaveService.getAllLeaveBalances(year));
    }

    @PutMapping("/admin/leaves/balances/{userId}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<LeaveBalance> setUserLeaveBalance(@PathVariable Long userId,
                                                            @Valid @RequestBody LeaveBalanceUpdateDto dto) {
        return ResponseEntity.ok(leaveService.setUserLeaveBalance(userId, dto));
    }

    @GetMapping("/leaves/requests")
    public ResponseEntity<List<LeaveRequestViewDto>> listLeaveRequests(Authentication auth) {
        return ResponseEntity.ok(leaveService.getLeaveRequests(auth.getName()));
    }

    @PostMapping("/leaves/requests")
    public ResponseEntity<LeaveRequestViewDto> submitLeaveRequest(@Valid @RequestBody LeaveRequestDto dto,
                                                                  Authentication auth) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(leaveService.submitLeaveRequest(auth.getName(), dto));
    }

    @PostMapping("/leaves/requests/{id}/approve")
    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER', 'EMPLOYEE')")
    public ResponseEntity<LeaveRequestViewDto> approveLeave(@PathVariable Long id,
                                                            @RequestBody(required = false) ProcurementReviewDto review,
                                                            Authentication auth) {
        String remarks = review != null ? review.getRemarks() : "Approved";
        return ResponseEntity.ok(leaveService.approveLeaveRequest(id, auth.getName(), remarks));
    }

    @PostMapping("/leaves/requests/{id}/reject")
    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER', 'EMPLOYEE')")
    public ResponseEntity<LeaveRequestViewDto> rejectLeave(@PathVariable Long id,
                                                           @RequestBody ProcurementReviewDto review,
                                                           Authentication auth) {
        String remarks = review != null ? review.getRemarks() : "";
        return ResponseEntity.ok(leaveService.rejectLeaveRequest(id, auth.getName(), remarks));
    }

    @PostMapping("/leaves/requests/{id}/cancel")
    public ResponseEntity<LeaveRequestViewDto> cancelLeave(@PathVariable Long id, Authentication auth) {
        return ResponseEntity.ok(leaveService.cancelLeaveRequest(id, auth.getName()));
    }
}

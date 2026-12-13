package com.rpindustries.chemtrack.service;

import com.rpindustries.chemtrack.dto.LeaveBalanceUpdateDto;
import com.rpindustries.chemtrack.dto.LeaveRequestDto;
import com.rpindustries.chemtrack.dto.LeaveRequestViewDto;
import com.rpindustries.chemtrack.entity.*;
import com.rpindustries.chemtrack.exception.ResourceNotFoundException;
import com.rpindustries.chemtrack.repository.LeaveBalanceRepository;
import com.rpindustries.chemtrack.repository.LeaveRequestRepository;
import com.rpindustries.chemtrack.repository.ShiftCoverageNoticeRepository;
import com.rpindustries.chemtrack.repository.UserAccountRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Service
public class LeaveService {

    private final LeaveBalanceRepository balanceRepo;
    private final LeaveRequestRepository requestRepo;
    private final ShiftCoverageNoticeRepository coverageRepo;
    private final UserAccountRepository userRepo;
    private final AuditService auditService;

    private final int defaultSick;
    private final int defaultPersonal;
    private final int defaultAssigned;
    private final int defaultPaid;
    private final int monthlyExtraAllowance;

    public LeaveService(LeaveBalanceRepository balanceRepo,
                        LeaveRequestRepository requestRepo,
                        ShiftCoverageNoticeRepository coverageRepo,
                        UserAccountRepository userRepo,
                        AuditService auditService,
                        @Value("${chemtrack.leave.default-sick:8}") int defaultSick,
                        @Value("${chemtrack.leave.default-personal:7}") int defaultPersonal,
                        @Value("${chemtrack.leave.default-assigned:5}") int defaultAssigned,
                        @Value("${chemtrack.leave.default-paid:10}") int defaultPaid,
                        @Value("${chemtrack.leave.monthly-extra:2}") int monthlyExtraAllowance) {
        this.balanceRepo = balanceRepo;
        this.requestRepo = requestRepo;
        this.coverageRepo = coverageRepo;
        this.userRepo = userRepo;
        this.auditService = auditService;
        this.defaultSick = defaultSick;
        this.defaultPersonal = defaultPersonal;
        this.defaultAssigned = defaultAssigned;
        this.defaultPaid = defaultPaid;
        this.monthlyExtraAllowance = monthlyExtraAllowance;
    }

    @Transactional
    public LeaveBalance ensureBalanceForUser(UserAccount user, int year) {
        return balanceRepo.findByUserIdAndLeaveYear(user.getId(), year)
                .orElseGet(() -> {
                    LeaveBalance b = new LeaveBalance();
                    b.setUserId(user.getId());
                    b.setUsername(user.getUsername());
                    b.setFullName(user.getFullName());
                    b.setLeaveYear(year);
                    b.setCycleType(LeaveCycle.YEARLY);
                    b.setSickAllocated(defaultSick);
                    b.setPersonalAllocated(defaultPersonal);
                    b.setAssignedAllocated(defaultAssigned);
                    b.setPaidAllocated(defaultPaid);
                    b.setMonthlyExtraAllocated(monthlyExtraAllowance);
                    b.setMonthlyExtraUsed(0);
                    b.setEmergencyUsed(0);
                    b.setLastAccrualMonth(YearMonth.now().toString());
                    return balanceRepo.save(b);
                });
    }

    @Transactional
    public LeaveBalance getMyLeaveBalance(String username, Integer year) {
        int targetYear = year != null ? year : LocalDate.now().getYear();
        UserAccount user = userRepo.findByUsername(username)
                .orElseThrow(() -> new ResourceNotFoundException("User not found: " + username));
        return ensureBalanceForUser(user, targetYear);
    }

    @Transactional
    public List<LeaveBalance> getAllLeaveBalances(Integer year) {
        int targetYear = year != null ? year : LocalDate.now().getYear();
        List<UserAccount> users = userRepo.findAll();
        List<LeaveBalance> balances = new ArrayList<>();
        for (UserAccount u : users) {
            balances.add(ensureBalanceForUser(u, targetYear));
        }
        return balances;
    }

    @Transactional
    public LeaveBalance setUserLeaveBalance(Long userId, LeaveBalanceUpdateDto dto) {
        UserAccount user = userRepo.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found: " + userId));

        LeaveBalance balance = ensureBalanceForUser(user, dto.getLeaveYear());
        balance.setCycleType(dto.getCycleType());
        balance.setSickAllocated(dto.getSickAllocated());
        balance.setPersonalAllocated(dto.getPersonalAllocated());
        balance.setAssignedAllocated(dto.getAssignedAllocated());
        balance.setPaidAllocated(dto.getPaidAllocated());

        LeaveBalance saved = balanceRepo.save(balance);
        auditService.log(AuditAction.SET_LEAVE_BALANCE, "LeaveBalance", user.getEmployeeCode(),
                "Set " + dto.getCycleType() + " leave quota for " + user.getUsername() + " (" + dto.getLeaveYear() + ")");
        return saved;
    }

    @Transactional
    public LeaveRequestViewDto submitLeaveRequest(String username, LeaveRequestDto dto) {
        if (dto.getEndDate().isBefore(dto.getStartDate())) {
            throw new IllegalArgumentException("End date cannot be before start date.");
        }

        UserAccount user = userRepo.findByUsername(username)
                .orElseThrow(() -> new ResourceNotFoundException("User not found: " + username));

        int days = (int) ChronoUnit.DAYS.between(dto.getStartDate(), dto.getEndDate()) + 1;
        int year = dto.getStartDate().getYear();
        LeaveBalance balance = ensureBalanceForUser(user, year);

        if (dto.getLeaveType() != LeaveType.EMERGENCY) {
            int remaining = getRemainingForType(balance, dto.getLeaveType());
            if (days > remaining) {
                throw new IllegalStateException("Insufficient " + dto.getLeaveType()
                        + " leave balance. Requested " + days + " day(s), remaining " + remaining + ".");
            }
        }

        LeaveRequest req = new LeaveRequest();
        req.setRequestCode("LVE-" + UUID.randomUUID().toString().substring(0, 6).toUpperCase());
        req.setUserId(user.getId());
        req.setUsername(user.getUsername());
        req.setFullName(user.getFullName());
        req.setUserRole(user.getRole());
        req.setLeaveType(dto.getLeaveType());
        req.setStartDate(dto.getStartDate());
        req.setEndDate(dto.getEndDate());
        req.setDaysCount(days);
        req.setReason(dto.getReason().trim());
        req.setShiftName(user.getAssignedShiftName());
        req.setApproverUserId(user.getReportingToUserId());
        req.setApproverName(user.getReportingToName() != null ? user.getReportingToName() : "Plant Manager");
        req.setStatus(LeaveStatus.PENDING);
        req.setCreatedAt(LocalDateTime.now());

        LeaveRequest saved = requestRepo.save(req);

        if (user.getAssignedShiftName() != null && !user.getAssignedShiftName().isBlank()) {
            ShiftCoverageNotice notice = new ShiftCoverageNotice();
            notice.setNoticeCode("COV-" + UUID.randomUUID().toString().substring(0, 6).toUpperCase());
            notice.setAbsentUserId(user.getId());
            notice.setAbsentUsername(user.getUsername());
            notice.setAbsentFullName(user.getFullName());
            notice.setAbsentUserRole(user.getRole());
            notice.setSupervisorUserId(user.getReportingToUserId());
            notice.setShiftName(user.getAssignedShiftName());
            notice.setAbsenceDate(dto.getStartDate());
            notice.setPrivateReason(dto.getReason().trim());
            notice.setStatus(CoverageStatus.NEEDS_COVER);
            coverageRepo.save(notice);
        }

        auditService.log(AuditAction.SUBMIT_LEAVE_REQUEST, "LeaveRequest", saved.getRequestCode(),
                "Requested " + days + " day(s) of " + dto.getLeaveType() + " leave");
        return LeaveRequestViewDto.from(saved, true);
    }

    public List<LeaveRequestViewDto> getLeaveRequests(String username) {
        UserAccount viewer = userRepo.findByUsername(username)
                .orElseThrow(() -> new ResourceNotFoundException("User not found: " + username));

        List<LeaveRequest> list;
        if (viewer.getRole() == Role.ADMIN || viewer.getRole() == Role.MANAGER) {
            list = requestRepo.findAllByOrderByCreatedAtDesc();
        } else if (viewer.getRole() == Role.EMPLOYEE) {
            List<Long> ids = new ArrayList<>();
            ids.add(viewer.getId());
            userRepo.findByReportingToUserId(viewer.getId()).forEach(w -> ids.add(w.getId()));
            list = requestRepo.findByUserIdInOrderByCreatedAtDesc(ids);
        } else {
            list = requestRepo.findByUserIdOrderByCreatedAtDesc(viewer.getId());
        }

        return list.stream()
                .map(req -> LeaveRequestViewDto.from(req, canViewPrivateReason(viewer, req)))
                .toList();
    }

    @Transactional
    public LeaveRequestViewDto approveLeaveRequest(Long requestId, String approverUsername, String remarks) {
        UserAccount approver = userRepo.findByUsername(approverUsername)
                .orElseThrow(() -> new ResourceNotFoundException("Approver not found: " + approverUsername));
        LeaveRequest req = requestRepo.findById(requestId)
                .orElseThrow(() -> new ResourceNotFoundException("Leave request not found: " + requestId));

        verifyApproverAuthority(approver, req);

        if (req.getStatus() != LeaveStatus.PENDING) {
            throw new IllegalStateException("Leave request is already " + req.getStatus() + ".");
        }

        UserAccount employee = userRepo.findById(req.getUserId())
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
        LeaveBalance balance = ensureBalanceForUser(employee, req.getStartDate().getYear());

        if (req.getLeaveType() != LeaveType.EMERGENCY) {
            int remaining = getRemainingForType(balance, req.getLeaveType());
            if (req.getDaysCount() > remaining) {
                throw new IllegalStateException("Cannot approve: insufficient " + req.getLeaveType() + " leave balance.");
            }
        }

        switch (req.getLeaveType()) {
            case SICK -> balance.setSickUsed(balance.getSickUsed() + req.getDaysCount());
            case PERSONAL -> balance.setPersonalUsed(balance.getPersonalUsed() + req.getDaysCount());
            case ASSIGNED -> balance.setAssignedUsed(balance.getAssignedUsed() + req.getDaysCount());
            case PAID -> balance.setPaidUsed(balance.getPaidUsed() + req.getDaysCount());
            case MONTHLY_EXTRA -> balance.setMonthlyExtraUsed(balance.getMonthlyExtraUsed() + req.getDaysCount());
            case EMERGENCY -> balance.setEmergencyUsed(balance.getEmergencyUsed() + req.getDaysCount());
        }
        balanceRepo.save(balance);

        req.setStatus(LeaveStatus.APPROVED);
        req.setReviewedByUsername(approverUsername);
        req.setReviewRemarks(remarks != null && !remarks.isBlank() ? remarks.trim() : "Approved");
        req.setReviewedAt(LocalDateTime.now());

        LeaveRequest saved = requestRepo.save(req);
        auditService.log(AuditAction.APPROVE_LEAVE_REQUEST, "LeaveRequest", saved.getRequestCode(),
                "Approved " + saved.getDaysCount() + " day(s) " + saved.getLeaveType() + " leave for " + saved.getUsername());
        return LeaveRequestViewDto.from(saved, true);
    }

    @Transactional
    public LeaveRequestViewDto rejectLeaveRequest(Long requestId, String approverUsername, String remarks) {
        UserAccount approver = userRepo.findByUsername(approverUsername)
                .orElseThrow(() -> new ResourceNotFoundException("Approver not found: " + approverUsername));
        LeaveRequest req = requestRepo.findById(requestId)
                .orElseThrow(() -> new ResourceNotFoundException("Leave request not found: " + requestId));

        verifyApproverAuthority(approver, req);

        if (req.getStatus() != LeaveStatus.PENDING) {
            throw new IllegalStateException("Leave request is already " + req.getStatus() + ".");
        }
        if (remarks == null || remarks.isBlank()) {
            throw new IllegalArgumentException("Rejection reason / remarks are required.");
        }

        req.setStatus(LeaveStatus.REJECTED);
        req.setReviewedByUsername(approverUsername);
        req.setReviewRemarks(remarks.trim());
        req.setReviewedAt(LocalDateTime.now());

        LeaveRequest saved = requestRepo.save(req);
        auditService.log(AuditAction.REJECT_LEAVE_REQUEST, "LeaveRequest", saved.getRequestCode(),
                "Rejected leave for " + saved.getUsername() + ": " + saved.getReviewRemarks());
        return LeaveRequestViewDto.from(saved, true);
    }

    @Transactional
    public LeaveRequestViewDto cancelLeaveRequest(Long requestId, String username) {
        LeaveRequest req = requestRepo.findById(requestId)
                .orElseThrow(() -> new ResourceNotFoundException("Leave request not found: " + requestId));

        if (!req.getUsername().equals(username)) {
            throw new IllegalStateException("You can only cancel your own leave requests.");
        }
        if (req.getStatus() != LeaveStatus.PENDING) {
            throw new IllegalStateException("Only PENDING leave requests can be cancelled.");
        }

        req.setStatus(LeaveStatus.CANCELLED);
        LeaveRequest saved = requestRepo.save(req);
        auditService.log(AuditAction.CANCEL_LEAVE_REQUEST, "LeaveRequest", saved.getRequestCode(),
                "Cancelled leave request by owner " + username);
        return LeaveRequestViewDto.from(saved, true);
    }

    private void verifyApproverAuthority(UserAccount approver, LeaveRequest req) {
        if (approver.getId().equals(req.getUserId())) {
            throw new AccessDeniedException("You cannot approve or reject your own leave request.");
        }
        if (approver.getRole() == Role.ADMIN || approver.getRole() == Role.MANAGER) {
            return;
        }
        if (approver.getRole() == Role.EMPLOYEE
                && req.getUserRole() == Role.WORKER
                && approver.getId().equals(req.getApproverUserId())) {
            return;
        }
        throw new AccessDeniedException("Only the direct supervisor or Manager/Admin can approve this leave request.");
    }

    private boolean canViewPrivateReason(UserAccount viewer, LeaveRequest req) {
        if (viewer.getRole() == Role.ADMIN || viewer.getRole() == Role.MANAGER) return true;
        if (viewer.getId().equals(req.getUserId())) return true;
        return viewer.getId().equals(req.getApproverUserId());
    }

    private int getRemainingForType(LeaveBalance b, LeaveType type) {
        return switch (type) {
            case SICK -> b.getSickAllocated() - b.getSickUsed();
            case PERSONAL -> b.getPersonalAllocated() - b.getPersonalUsed();
            case ASSIGNED -> b.getAssignedAllocated() - b.getAssignedUsed();
            case PAID -> b.getPaidAllocated() - b.getPaidUsed();
            case MONTHLY_EXTRA -> b.getMonthlyExtraRemaining();
            case EMERGENCY -> Integer.MAX_VALUE;
        };
    }
}

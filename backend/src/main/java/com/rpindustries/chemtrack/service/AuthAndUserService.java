package com.rpindustries.chemtrack.service;

import com.rpindustries.chemtrack.dto.*;
import com.rpindustries.chemtrack.entity.*;
import com.rpindustries.chemtrack.exception.AccountLockedException;
import com.rpindustries.chemtrack.exception.DuplicateResourceException;
import com.rpindustries.chemtrack.exception.ResourceNotFoundException;
import com.rpindustries.chemtrack.repository.RefreshTokenRepository;
import com.rpindustries.chemtrack.repository.UserAccountRepository;
import com.rpindustries.chemtrack.security.JwtService;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@Service
public class AuthAndUserService {

    private static final int MAX_FAILED_ATTEMPTS = 5;
    private static final int LOCK_DURATION_MINUTES = 15;

    private final UserAccountRepository userRepo;
    private final RefreshTokenRepository refreshTokenRepo;
    private final PasswordEncoder passwordEncoder;
    private final AuthenticationManager authenticationManager;
    private final JwtService jwtService;
    private final AuditService auditService;
    private final LeaveService leaveService;

    public AuthAndUserService(UserAccountRepository userRepo,
                              RefreshTokenRepository refreshTokenRepo,
                              PasswordEncoder passwordEncoder,
                              AuthenticationManager authenticationManager,
                              JwtService jwtService,
                              AuditService auditService,
                              LeaveService leaveService) {
        this.userRepo = userRepo;
        this.refreshTokenRepo = refreshTokenRepo;
        this.passwordEncoder = passwordEncoder;
        this.authenticationManager = authenticationManager;
        this.jwtService = jwtService;
        this.auditService = auditService;
        this.leaveService = leaveService;
    }

    public static class AuthBundle {
        private final AuthResponse response;
        private final String rawRefreshToken;

        public AuthBundle(AuthResponse response, String rawRefreshToken) {
            this.response = response;
            this.rawRefreshToken = rawRefreshToken;
        }

        public AuthResponse getResponse() { return response; }
        public String getRawRefreshToken() { return rawRefreshToken; }
    }

    @Transactional
    public AuthBundle signup(SignupRequest req) {
        String cleanUsername = req.getUsername().trim();
        String cleanEmail = req.getEmail().trim();

        if (userRepo.findByUsername(cleanUsername).isPresent()) {
            throw new DuplicateResourceException("Username already exists: " + cleanUsername);
        }
        if (userRepo.findByEmail(cleanEmail).isPresent()) {
            throw new DuplicateResourceException("Email already exists: " + cleanEmail);
        }

        UserAccount user = new UserAccount();
        user.setEmployeeCode("RPI-" + UUID.randomUUID().toString().substring(0, 6).toUpperCase());
        user.setUsername(cleanUsername);
        user.setFullName(req.getFullName().trim());
        user.setEmail(cleanEmail);
        user.setPasswordHash(passwordEncoder.encode(req.getPassword()));
        user.setRole(Role.USER);
        user.setDepartment(Department.UNASSIGNED);
        user.setJobTitle(JobTitle.UNASSIGNED);
        user.setBaseSalaryInr(new BigDecimal("30000.00"));
        user.setMustChangePassword(false);
        user.setActive(true);

        UserAccount saved = userRepo.save(user);
        leaveService.ensureBalanceForUser(saved, LocalDate.now().getYear());

        auditService.logExplicit(saved.getUsername(), saved.getRole().name(), AuditAction.USER_SIGNUP,
                "UserAccount", saved.getEmployeeCode(), "Self-registered new USER account");

        return issueTokens(saved);
    }

    @Transactional(noRollbackFor = {BadCredentialsException.class, AccountLockedException.class})
    public AuthBundle login(LoginRequest request) {
        String cleanUsername = request.getUsername().trim();
        UserAccount user = userRepo.findByUsername(cleanUsername).orElse(null);

        if (user != null && user.getLockedUntil() != null) {
            if (LocalDateTime.now().isBefore(user.getLockedUntil())) {
                long minsLeft = Math.max(1, Duration.between(LocalDateTime.now(), user.getLockedUntil()).toMinutes());
                auditService.logExplicit(cleanUsername, user.getRole().name(), AuditAction.LOGIN_FAILED,
                        "UserAccount", user.getEmployeeCode(), "Attempted login while account is locked");
                throw new AccountLockedException(
                        "Account temporarily locked due to repeated failed attempts. Try again in " + minsLeft + " minute(s).");
            } else {
                user.setLockedUntil(null);
                user.setFailedLoginAttempts(0);
                userRepo.save(user);
            }
        }

        try {
            authenticationManager.authenticate(
                    new UsernamePasswordAuthenticationToken(cleanUsername, request.getPassword())
            );
        } catch (BadCredentialsException ex) {
            handleFailedLogin(user, cleanUsername);
            throw ex;
        }

        if (user == null) {
            throw new ResourceNotFoundException("User not found");
        }

        user.setFailedLoginAttempts(0);
        user.setLockedUntil(null);
        userRepo.save(user);

        auditService.logExplicit(user.getUsername(), user.getRole().name(), AuditAction.USER_LOGIN,
                "UserAccount", user.getEmployeeCode(), "Logged in to Chem-Track");

        return issueTokens(user);
    }

    private void handleFailedLogin(UserAccount user, String attemptedUsername) {
        if (user == null) {
            auditService.logExplicit(attemptedUsername, "ANONYMOUS", AuditAction.LOGIN_FAILED,
                    "UserAccount", attemptedUsername, "Failed login for unknown username");
            return;
        }
        int nextAttempts = (user.getFailedLoginAttempts() == null ? 0 : user.getFailedLoginAttempts()) + 1;
        user.setFailedLoginAttempts(nextAttempts);

        if (nextAttempts >= MAX_FAILED_ATTEMPTS) {
            user.setLockedUntil(LocalDateTime.now().plusMinutes(LOCK_DURATION_MINUTES));
            userRepo.save(user);
            auditService.logExplicit(user.getUsername(), user.getRole().name(), AuditAction.ACCOUNT_LOCKED,
                    "UserAccount", user.getEmployeeCode(),
                    "Account locked for " + LOCK_DURATION_MINUTES + " mins after " + MAX_FAILED_ATTEMPTS + " failed logins");
            throw new AccountLockedException(
                    "Account locked for " + LOCK_DURATION_MINUTES + " minutes due to 5 failed login attempts.");
        }

        userRepo.save(user);
        auditService.logExplicit(user.getUsername(), user.getRole().name(), AuditAction.LOGIN_FAILED,
                "UserAccount", user.getEmployeeCode(), "Invalid password attempt (" + nextAttempts + "/" + MAX_FAILED_ATTEMPTS + ")");
    }

    @Transactional
    public AuthBundle refreshAccessToken(String rawRefreshToken) {
        if (rawRefreshToken == null || rawRefreshToken.isBlank()) {
            throw new IllegalArgumentException("Missing refresh token.");
        }

        String hash = jwtService.sha256Hex(rawRefreshToken);
        RefreshToken existing = refreshTokenRepo.findByTokenHash(hash)
                .orElseThrow(() -> new IllegalArgumentException("Invalid refresh session."));

        if (Boolean.TRUE.equals(existing.getRevoked()) || existing.getExpiresAt().isBefore(LocalDateTime.now())) {
            throw new IllegalArgumentException("Refresh session expired or revoked. Please sign in again.");
        }

        UserAccount user = userRepo.findById(existing.getUserId())
                .orElseThrow(() -> new ResourceNotFoundException("User account no longer exists."));
        if (!Boolean.TRUE.equals(user.getActive())) {
            throw new IllegalStateException("User account is disabled.");
        }

        existing.setRevoked(true);
        refreshTokenRepo.save(existing);

        return issueTokens(user);
    }

    @Transactional
    public void logout(String rawRefreshToken, String username) {
        if (rawRefreshToken != null && !rawRefreshToken.isBlank()) {
            String hash = jwtService.sha256Hex(rawRefreshToken);
            refreshTokenRepo.findByTokenHash(hash).ifPresent(rt -> {
                rt.setRevoked(true);
                refreshTokenRepo.save(rt);
            });
        }
        if (username != null && !username.isBlank()) {
            userRepo.findByUsername(username).ifPresent(u -> {
                revokeAllRefreshTokensForUser(u.getId());
                auditService.logExplicit(u.getUsername(), u.getRole().name(), AuditAction.USER_LOGOUT,
                        "UserAccount", u.getEmployeeCode(), "Signed out and invalidated refresh token");
            });
        }
    }

    @Transactional
    public void changePassword(String username, ChangePasswordRequest req) {
        UserAccount user = getByUsername(username);
        if (!passwordEncoder.matches(req.getCurrentPassword(), user.getPasswordHash())) {
            throw new IllegalArgumentException("Current password is incorrect.");
        }
        if (req.getCurrentPassword().equals(req.getNewPassword())) {
            throw new IllegalArgumentException("New password must differ from current password.");
        }

        user.setPasswordHash(passwordEncoder.encode(req.getNewPassword()));
        user.setMustChangePassword(false);
        userRepo.save(user);
        revokeAllRefreshTokensForUser(user.getId());

        auditService.logExplicit(user.getUsername(), user.getRole().name(), AuditAction.PASSWORD_CHANGED,
                "UserAccount", user.getEmployeeCode(), "Password updated by user");
    }

    @Transactional
    public void forgotPasswordReset(ForgotPasswordRequest req) {
        UserAccount user = userRepo.findByUsername(req.getUsername().trim())
                .orElseThrow(() -> new IllegalArgumentException("Verification failed: account details do not match."));

        if (!user.getEmail().equalsIgnoreCase(req.getEmail().trim())
                || !user.getEmployeeCode().equalsIgnoreCase(req.getEmployeeCode().trim())) {
            throw new IllegalArgumentException("Verification failed: email or employee code does not match.");
        }

        user.setPasswordHash(passwordEncoder.encode(req.getNewPassword()));
        user.setMustChangePassword(false);
        user.setFailedLoginAttempts(0);
        user.setLockedUntil(null);
        userRepo.save(user);
        revokeAllRefreshTokensForUser(user.getId());

        auditService.logExplicit(user.getUsername(), user.getRole().name(), AuditAction.PASSWORD_RESET,
                "UserAccount", user.getEmployeeCode(), "Password reset completed after identity verification");
    }

    private AuthBundle issueTokens(UserAccount user) {
        String accessToken = jwtService.generateAccessToken(user);
        String rawRefresh = jwtService.generateRawRefreshToken();

        RefreshToken rt = new RefreshToken();
        rt.setTokenHash(jwtService.sha256Hex(rawRefresh));
        rt.setUserId(user.getId());
        rt.setUsername(user.getUsername());
        rt.setExpiresAt(LocalDateTime.now().plusNanos(jwtService.getRefreshExpirationMs() * 1_000_000L));
        rt.setRevoked(false);
        refreshTokenRepo.save(rt);

        return new AuthBundle(toAuthResponse(user, accessToken), rawRefresh);
    }

    private void revokeAllRefreshTokensForUser(Long userId) {
        List<RefreshToken> activeTokens = refreshTokenRepo.findByUserIdAndRevokedFalse(userId);
        for (RefreshToken t : activeTokens) {
            t.setRevoked(true);
        }
        refreshTokenRepo.saveAll(activeTokens);
    }

    public UserAccount getByUsername(String username) {
        return userRepo.findByUsername(username)
                .orElseThrow(() -> new ResourceNotFoundException("User not found: " + username));
    }

    public List<UserSummaryDto> getAllUsers() {
        return userRepo.findAll().stream().map(UserSummaryDto::from).toList();
    }

    public List<UserSummaryDto> getSupervisors() {
        return userRepo.findAll().stream()
                .filter(u -> u.getRole() == Role.EMPLOYEE || u.getRole() == Role.MANAGER)
                .map(UserSummaryDto::from)
                .toList();
    }

    @Transactional
    public UserSummaryDto createUser(CreateUserRequest req) {
        if (userRepo.findByUsername(req.getUsername().trim()).isPresent()) {
            throw new DuplicateResourceException("Username already exists: " + req.getUsername());
        }
        if (userRepo.findByEmail(req.getEmail().trim()).isPresent()) {
            throw new DuplicateResourceException("Email already exists: " + req.getEmail());
        }
        if (req.getRole() == Role.ADMIN && userRepo.countByRole(Role.ADMIN) >= 1) {
            throw new IllegalStateException("Only one ADMIN account is permitted in the system.");
        }

        UserAccount user = new UserAccount();
        user.setEmployeeCode(req.getEmployeeCode().trim().toUpperCase());
        user.setUsername(req.getUsername().trim());
        user.setFullName(req.getFullName().trim());
        user.setEmail(req.getEmail().trim());
        user.setPasswordHash(passwordEncoder.encode(req.getPassword()));
        user.setRole(req.getRole());
        user.setDepartment(req.getDepartment() != null ? req.getDepartment() : Department.PRODUCTION);
        user.setJobTitle(req.getJobTitle() != null ? req.getJobTitle() : JobTitle.CHEMICAL_ENGINEER);
        user.setAssignedShiftName(req.getAssignedShiftName());
        user.setBaseSalaryInr(req.getBaseSalaryInr() != null ? req.getBaseSalaryInr() : new BigDecimal("30000.00"));
        user.setMustChangePassword(true);
        user.setActive(true);

        applySupervisor(user, req.getReportingToUserId());

        UserAccount saved = userRepo.save(user);
        leaveService.ensureBalanceForUser(saved, LocalDate.now().getYear());

        auditService.log(AuditAction.CREATE_USER, "UserAccount", saved.getEmployeeCode(),
                "Admin created " + saved.getUsername() + " (" + saved.getRole() + ", " + saved.getDepartment() + ")");
        return UserSummaryDto.from(saved);
    }

    @Transactional
    public UserSummaryDto updateUserRole(Long userId, UpdateUserRoleRequest req, String adminUsername) {
        UserAccount user = userRepo.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found: " + userId));

        Role newRole = req.getRole();
        if (user.getUsername().equals(adminUsername) && newRole != Role.ADMIN) {
            throw new IllegalStateException("Admin cannot downgrade their own active ADMIN role.");
        }
        if (newRole == Role.ADMIN && user.getRole() != Role.ADMIN && userRepo.countByRole(Role.ADMIN) >= 1) {
            throw new IllegalStateException("Only one ADMIN account is permitted in the system.");
        }

        Role oldRole = user.getRole();
        user.setRole(newRole);

        if (req.getDepartment() != null) user.setDepartment(req.getDepartment());
        if (req.getJobTitle() != null) user.setJobTitle(req.getJobTitle());
        if (req.getBaseSalaryInr() != null) user.setBaseSalaryInr(req.getBaseSalaryInr());
        if (req.getAssignedShiftName() != null) {
            user.setAssignedShiftName(req.getAssignedShiftName().isBlank() ? null : req.getAssignedShiftName());
        }

        if (newRole == Role.ADMIN || newRole == Role.MANAGER) {
            user.setReportingToUserId(null);
            user.setReportingToName(null);
        } else {
            applySupervisor(user, req.getReportingToUserId());
        }

        if (req.getActive() != null) {
            if (user.getUsername().equals(adminUsername) && !req.getActive()) {
                throw new IllegalStateException("Admin cannot deactivate their own account.");
            }
            user.setActive(req.getActive());
        }

        UserAccount saved = userRepo.save(user);
        auditService.log(AuditAction.UPDATE_USER_ROLE, "UserAccount", saved.getEmployeeCode(),
                "Updated " + saved.getUsername() + ": " + oldRole + " -> " + newRole
                        + " | Dept: " + saved.getDepartment() + " | Job: " + saved.getJobTitle());
        return UserSummaryDto.from(saved);
    }

    private void applySupervisor(UserAccount user, Long reportingToUserId) {
        if (reportingToUserId != null) {
            UserAccount supervisor = userRepo.findById(reportingToUserId)
                    .orElseThrow(() -> new ResourceNotFoundException("Reporting supervisor not found"));
            user.setReportingToUserId(supervisor.getId());
            user.setReportingToName(supervisor.getFullName() + " (" + supervisor.getRole().name() + ")");
        } else {
            user.setReportingToUserId(null);
            user.setReportingToName(null);
        }
    }

    private AuthResponse toAuthResponse(UserAccount u, String token) {
        return new AuthResponse(
                token,
                u.getId(),
                u.getEmployeeCode(),
                u.getUsername(),
                u.getFullName(),
                u.getEmail(),
                u.getRole().name(),
                u.getDepartment().name(),
                u.getJobTitle().name(),
                u.getAssignedShiftName(),
                u.getReportingToName(),
                u.getBaseSalaryInr(),
                Boolean.TRUE.equals(u.getMustChangePassword())
        );
    }
}

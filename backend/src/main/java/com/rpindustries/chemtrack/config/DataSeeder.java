package com.rpindustries.chemtrack.config;

import com.rpindustries.chemtrack.entity.*;
import com.rpindustries.chemtrack.repository.UserAccountRepository;
import com.rpindustries.chemtrack.service.AuditService;
import com.rpindustries.chemtrack.service.LeaveService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.env.Environment;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;

@Configuration
public class DataSeeder {

    private static final Logger log = LoggerFactory.getLogger(DataSeeder.class);

    @Value("${chemtrack.admin.username:}")
    private String adminUsername;

    @Value("${chemtrack.admin.password:}")
    private String adminPassword;

    @Value("${chemtrack.admin.email:admin@rpindustries.com}")
    private String adminEmail;

    @Value("${chemtrack.admin.full-name:Plant Admin}")
    private String adminFullName;

    @Value("${chemtrack.admin.sync-on-startup:true}")
    private boolean syncAdminOnStartup;

    @Value("${chemtrack.dev.default-password:}")
    private String devSeedPassword;

    @Bean
    CommandLineRunner seedUsers(Environment environment,
                                UserAccountRepository userRepo,
                                PasswordEncoder passwordEncoder,
                                LeaveService leaveService,
                                AuditService auditService) {
        return args -> {
            bootstrapSingleAdmin(userRepo, passwordEncoder, leaveService, auditService);

            List<String> profiles = Arrays.asList(environment.getActiveProfiles());
            if (profiles.contains("dev") || profiles.contains("h2")) {
                seedDevDemoUsers(userRepo, passwordEncoder, leaveService);
            }
        };
    }

    private void bootstrapSingleAdmin(UserAccountRepository userRepo,
                                      PasswordEncoder passwordEncoder,
                                      LeaveService leaveService,
                                      AuditService auditService) {
        List<UserAccount> existingAdmins = userRepo.findByRole(Role.ADMIN);

        if (adminUsername == null || adminUsername.isBlank()
                || adminPassword == null || adminPassword.isBlank()) {
            if (existingAdmins.isEmpty()) {
                log.warn("No ADMIN account exists and CHEMTRACK_ADMIN_USERNAME / CHEMTRACK_ADMIN_PASSWORD are not set.");
            }
            return;
        }

        String trimmedUsername = adminUsername.trim();
        String trimmedEmail = (adminEmail != null && !adminEmail.isBlank()) ? adminEmail.trim() : "admin@rpindustries.com";
        String trimmedFullName = (adminFullName != null && !adminFullName.isBlank()) ? adminFullName.trim() : "Plant Admin";

        if (existingAdmins.isEmpty()) {
            UserAccount admin = new UserAccount();
            admin.setEmployeeCode("RPI-001");
            admin.setUsername(trimmedUsername);
            admin.setFullName(trimmedFullName);
            admin.setEmail(trimmedEmail);
            admin.setPasswordHash(passwordEncoder.encode(adminPassword));
            admin.setRole(Role.ADMIN);
            admin.setDepartment(Department.IT_GOVERNANCE);
            admin.setJobTitle(JobTitle.PLANT_ADMIN);
            admin.setBaseSalaryInr(new BigDecimal("85000.00"));
            admin.setMustChangePassword(false);
            admin.setActive(true);

            UserAccount savedAdmin = userRepo.save(admin);
            leaveService.ensureBalanceForUser(savedAdmin, LocalDate.now().getYear());
            auditService.logExplicit(savedAdmin.getUsername(), Role.ADMIN.name(), AuditAction.ADMIN_BOOTSTRAP,
                    "UserAccount", savedAdmin.getEmployeeCode(), "Bootstrapped single initial ADMIN from environment variables");
            log.info("Bootstrapped single ADMIN account '{}'.", savedAdmin.getUsername());
        } else if (syncAdminOnStartup) {
            UserAccount existing = existingAdmins.get(0);
            existing.setUsername(trimmedUsername);
            existing.setFullName(trimmedFullName);
            existing.setEmail(trimmedEmail);
            existing.setPasswordHash(passwordEncoder.encode(adminPassword));
            existing.setActive(true);
            userRepo.save(existing);
            leaveService.ensureBalanceForUser(existing, LocalDate.now().getYear());
            log.info("Synchronized single ADMIN account '{}' with startup environment variables.", existing.getUsername());
        }
    }

    private void seedDevDemoUsers(UserAccountRepository userRepo,
                                  PasswordEncoder passwordEncoder,
                                  LeaveService leaveService) {
        if (userRepo.findByUsername("manager").isPresent()) {
            return;
        }

        String tempPass = (devSeedPassword != null && !devSeedPassword.isBlank())
                ? devSeedPassword
                : "Dev#" + UUID.randomUUID().toString().substring(0, 8);

        if (devSeedPassword == null || devSeedPassword.isBlank()) {
            log.info("[DEV PROFILE] Generated temporary demo user password (mustChangePassword=true): {}", tempPass);
        }

        String hash = passwordEncoder.encode(tempPass);

        UserAccount manager = makeDevUser("RPI-002", "manager", "Rajesh Sharma",
                "rajesh.manager@rpindustries.com", hash, Role.MANAGER, Department.PRODUCTION,
                JobTitle.PLANT_MANAGER, "MORNING SHIFT", null, null, new BigDecimal("65000.00"));
        manager = userRepo.save(manager);
        leaveService.ensureBalanceForUser(manager, LocalDate.now().getYear());

        UserAccount employee = makeDevUser("RPI-101", "employee", "Vikram Solanki",
                "vikram.emp@rpindustries.com", hash, Role.EMPLOYEE, Department.QUALITY_CONTROL,
                JobTitle.QC_CHEMIST, "MORNING SHIFT", manager.getId(),
                manager.getFullName() + " (MANAGER)", new BigDecimal("42000.00"));
        employee = userRepo.save(employee);
        leaveService.ensureBalanceForUser(employee, LocalDate.now().getYear());

        UserAccount worker = makeDevUser("RPI-201", "worker", "Suresh Gohil",
                "suresh.worker@rpindustries.com", hash, Role.WORKER, Department.PRODUCTION,
                JobTitle.REACTOR_OPERATOR, "NIGHT SHIFT", employee.getId(),
                employee.getFullName() + " (EMPLOYEE)", new BigDecimal("28000.00"));
        worker = userRepo.save(worker);
        leaveService.ensureBalanceForUser(worker, LocalDate.now().getYear());
    }

    private UserAccount makeDevUser(String code, String username, String fullName, String email, String hash,
                                    Role role, Department dept, JobTitle jobTitle, String shift,
                                    Long reportingId, String reportingName, BigDecimal salary) {
        UserAccount u = new UserAccount();
        u.setEmployeeCode(code);
        u.setUsername(username);
        u.setFullName(fullName);
        u.setEmail(email);
        u.setPasswordHash(hash);
        u.setRole(role);
        u.setDepartment(dept);
        u.setJobTitle(jobTitle);
        u.setAssignedShiftName(shift);
        u.setReportingToUserId(reportingId);
        u.setReportingToName(reportingName);
        u.setBaseSalaryInr(salary);
        u.setMustChangePassword(true);
        u.setActive(true);
        return u;
    }
}

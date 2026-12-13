package com.rpindustries.chemtrack.controller;

import com.rpindustries.chemtrack.dto.CreateUserRequest;
import com.rpindustries.chemtrack.dto.UpdateUserRoleRequest;
import com.rpindustries.chemtrack.dto.UserSummaryDto;
import com.rpindustries.chemtrack.entity.Department;
import com.rpindustries.chemtrack.entity.JobTitle;
import com.rpindustries.chemtrack.entity.Role;
import com.rpindustries.chemtrack.service.AuthAndUserService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.Arrays;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/admin/users")
@PreAuthorize("hasRole('ADMIN')")
public class AdminUserController {

    private final AuthAndUserService userService;

    public AdminUserController(AuthAndUserService userService) {
        this.userService = userService;
    }

    @GetMapping
    public ResponseEntity<List<UserSummaryDto>> listAllUsers() {
        return ResponseEntity.ok(userService.getAllUsers());
    }

    @GetMapping("/supervisors")
    public ResponseEntity<List<UserSummaryDto>> listSupervisors() {
        return ResponseEntity.ok(userService.getSupervisors());
    }

    @GetMapping("/enums")
    public ResponseEntity<Map<String, List<String>>> getOrgEnums() {
        return ResponseEntity.ok(Map.of(
                "roles", Arrays.stream(Role.values()).map(Enum::name).toList(),
                "departments", Arrays.stream(Department.values()).map(Enum::name).toList(),
                "jobTitles", Arrays.stream(JobTitle.values()).map(Enum::name).toList()
        ));
    }

    @PostMapping
    public ResponseEntity<UserSummaryDto> createUser(@Valid @RequestBody CreateUserRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(userService.createUser(request));
    }

    @PatchMapping("/{userId}/role")
    public ResponseEntity<UserSummaryDto> updateUserRole(@PathVariable Long userId,
                                                         @Valid @RequestBody UpdateUserRoleRequest request,
                                                         Authentication auth) {
        return ResponseEntity.ok(userService.updateUserRole(userId, request, auth.getName()));
    }
}

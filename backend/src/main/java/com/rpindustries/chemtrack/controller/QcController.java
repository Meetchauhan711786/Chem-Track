package com.rpindustries.chemtrack.controller;

import com.rpindustries.chemtrack.dto.AdminMasterDtos;
import com.rpindustries.chemtrack.dto.QcManagerDecisionRequest;
import com.rpindustries.chemtrack.dto.QcSubmissionRequest;
import com.rpindustries.chemtrack.entity.QcInspection;
import com.rpindustries.chemtrack.entity.Role;
import com.rpindustries.chemtrack.service.QcInspectionService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/qc")
public class QcController {

    private final QcInspectionService qcService;

    public QcController(QcInspectionService qcService) {
        this.qcService = qcService;
    }

    @GetMapping
    public ResponseEntity<List<QcInspection>> listInspections() {
        return ResponseEntity.ok(qcService.getAllInspections());
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER')")
    public ResponseEntity<QcInspection> createInspection(@Valid @RequestBody AdminMasterDtos.CreateQcRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(qcService.createInspection(request));
    }

    @PostMapping("/{id}/submit")
    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER', 'EMPLOYEE', 'WORKER')")
    public ResponseEntity<QcInspection> submitTestResults(@PathVariable Long id,
                                                          @Valid @RequestBody QcSubmissionRequest request,
                                                          Authentication auth) {
        String name = auth.getAuthorities().stream()
                .findFirst().map(a -> a.getAuthority().replace("ROLE_", "")).orElse("USER");
        Role role = Role.valueOf(name);
        return ResponseEntity.ok(qcService.submitTestResults(id, request, auth.getName(), role));
    }

    @PostMapping("/{id}/verify")
    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER')")
    public ResponseEntity<QcInspection> verifyInspection(@PathVariable Long id,
                                                         @Valid @RequestBody QcManagerDecisionRequest request,
                                                         Authentication auth) {
        return ResponseEntity.ok(qcService.managerVerifyDecision(id, request, auth.getName()));
    }
}

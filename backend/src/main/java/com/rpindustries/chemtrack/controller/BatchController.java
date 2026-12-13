package com.rpindustries.chemtrack.controller;

import com.rpindustries.chemtrack.dto.*;
import com.rpindustries.chemtrack.entity.BatchChemicalUsage;
import com.rpindustries.chemtrack.entity.ProductionBatch;
import com.rpindustries.chemtrack.entity.Role;
import com.rpindustries.chemtrack.service.ProductionBatchService;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1")
public class BatchController {

    private final ProductionBatchService batchService;

    public BatchController(ProductionBatchService batchService) {
        this.batchService = batchService;
    }

    @GetMapping("/batches")
    public ResponseEntity<List<ProductionBatch>> listBatches(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "50") int size) {
        return ResponseEntity.ok(batchService.listBatches(PageRequest.of(page, size)).getContent());
    }

    @GetMapping("/batches/paged")
    public ResponseEntity<Page<ProductionBatch>> listBatchesPaged(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return ResponseEntity.ok(batchService.listBatches(PageRequest.of(page, size)));
    }

    @GetMapping("/batches/{batchId}")
    public ResponseEntity<BatchDetailDto> getBatchDetails(@PathVariable String batchId) {
        return ResponseEntity.ok(batchService.getBatchDetails(batchId));
    }

    @PostMapping("/batches")
    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER', 'EMPLOYEE', 'WORKER')")
    public ResponseEntity<ProductionBatch> createBatch(@Valid @RequestBody BatchRequest request,
                                                       Authentication auth) {
        Role role = extractRole(auth);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(batchService.registerBatch(request, auth.getName(), role));
    }

    @PostMapping("/batches/{batchId}/usages")
    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER', 'EMPLOYEE', 'WORKER')")
    public ResponseEntity<List<BatchChemicalUsage>> logChemicalUsage(@PathVariable String batchId,
                                                                     @Valid @RequestBody BatchChemicalUsageRequest request,
                                                                     Authentication auth) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(batchService.logChemicalUsage(batchId, request, auth.getName()));
    }

    @GetMapping("/dashboard/summary")
    public ResponseEntity<DashboardSummaryDto> getSummary() {
        return ResponseEntity.ok(batchService.getDashboardSummary());
    }

    private Role extractRole(Authentication auth) {
        String name = auth.getAuthorities().stream()
                .findFirst().map(a -> a.getAuthority().replace("ROLE_", "")).orElse("USER");
        return Role.valueOf(name);
    }
}

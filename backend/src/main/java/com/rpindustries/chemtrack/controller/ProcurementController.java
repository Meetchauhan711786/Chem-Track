package com.rpindustries.chemtrack.controller;

import com.rpindustries.chemtrack.dto.*;
import com.rpindustries.chemtrack.entity.ProcurementRequest;
import com.rpindustries.chemtrack.entity.Role;
import com.rpindustries.chemtrack.service.ChemicalService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/procurement")
public class ProcurementController {

    private final ChemicalService chemicalService;

    public ProcurementController(ChemicalService chemicalService) {
        this.chemicalService = chemicalService;
    }

    @PostMapping("/buy")
    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER')")
    public ResponseEntity<TradeResponse> buyChemical(@Valid @RequestBody TradeRequest request,
                                                     Authentication auth) {
        return ResponseEntity.ok(chemicalService.buyChemical(request, auth.getName()));
    }

    @PostMapping("/requests")
    public ResponseEntity<ProcurementRequest> createRequest(@Valid @RequestBody ProcurementRequestDto dto,
                                                            Authentication auth) {
        Role role = extractRole(auth);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(chemicalService.submitPurchaseRequest(dto, auth.getName(), role));
    }

    @GetMapping("/requests")
    public ResponseEntity<List<ProcurementRequest>> listRequests(Authentication auth) {
        Role role = extractRole(auth);
        return ResponseEntity.ok(chemicalService.getPurchaseRequests(auth.getName(), role));
    }

    @PostMapping("/requests/{id}/approve")
    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER')")
    public ResponseEntity<ProcurementRequest> approveRequest(@PathVariable Long id,
                                                             @RequestBody(required = false) ProcurementReviewDto review,
                                                             Authentication auth) {
        String remarks = review != null ? review.getRemarks() : "Approved";
        return ResponseEntity.ok(chemicalService.approvePurchaseRequest(id, auth.getName(), remarks));
    }

    @PostMapping("/requests/{id}/reject")
    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER')")
    public ResponseEntity<ProcurementRequest> rejectRequest(@PathVariable Long id,
                                                            @RequestBody ProcurementReviewDto review,
                                                            Authentication auth) {
        String remarks = review != null ? review.getRemarks() : "";
        return ResponseEntity.ok(chemicalService.rejectPurchaseRequest(id, auth.getName(), remarks));
    }

    private Role extractRole(Authentication auth) {
        String name = auth.getAuthorities().stream()
                .findFirst().map(a -> a.getAuthority().replace("ROLE_", "")).orElse("USER");
        return Role.valueOf(name);
    }
}

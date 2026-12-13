package com.rpindustries.chemtrack.controller;

import com.rpindustries.chemtrack.dto.TradeRequest;
import com.rpindustries.chemtrack.dto.TradeResponse;
import com.rpindustries.chemtrack.service.ChemicalService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/distribution")
public class DistributionController {

    private final ChemicalService chemicalService;

    public DistributionController(ChemicalService chemicalService) {
        this.chemicalService = chemicalService;
    }

    @PostMapping("/sell")
    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER')")
    public ResponseEntity<TradeResponse> sellChemical(@Valid @RequestBody TradeRequest request,
                                                      Authentication auth) {
        return ResponseEntity.ok(chemicalService.sellChemical(request, auth.getName()));
    }
}

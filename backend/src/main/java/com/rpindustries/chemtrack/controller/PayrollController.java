package com.rpindustries.chemtrack.controller;

import com.rpindustries.chemtrack.entity.PayrollRecord;
import com.rpindustries.chemtrack.entity.Role;
import com.rpindustries.chemtrack.service.PayrollService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/payroll")
public class PayrollController {

    private final PayrollService payrollService;

    public PayrollController(PayrollService payrollService) {
        this.payrollService = payrollService;
    }

    @GetMapping
    public ResponseEntity<List<PayrollRecord>> listPayroll(Authentication auth) {
        String name = auth.getAuthorities().stream()
                .findFirst().map(a -> a.getAuthority().replace("ROLE_", "")).orElse("USER");
        return ResponseEntity.ok(payrollService.getPayrollForUser(auth.getName(), Role.valueOf(name)));
    }

    @PostMapping("/process")
    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER')")
    public ResponseEntity<List<PayrollRecord>> processMonthEnd(
            @RequestBody(required = false) Map<String, String> body,
            Authentication auth) {
        String month = body != null ? body.get("payrollMonth") : null;
        return ResponseEntity.ok(payrollService.processMonthlyPayroll(month, auth.getName()));
    }
}

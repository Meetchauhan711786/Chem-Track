package com.rpindustries.chemtrack.controller;

import com.rpindustries.chemtrack.entity.*;
import com.rpindustries.chemtrack.repository.*;
import com.rpindustries.chemtrack.service.AlertSchedulerService;
import com.rpindustries.chemtrack.service.InvoiceAndPdfReportService;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1")
public class ReportAndAlertController {

    private final InvoiceAndPdfReportService pdfService;
    private final AlertSchedulerService alertService;
    private final ChemicalRepository chemicalRepo;
    private final StockLotRepository lotRepo;
    private final TradeTransactionRepository txRepo;
    private final AttendanceRecordRepository attendanceRepo;

    public ReportAndAlertController(InvoiceAndPdfReportService pdfService,
                                    AlertSchedulerService alertService,
                                    ChemicalRepository chemicalRepo,
                                    StockLotRepository lotRepo,
                                    TradeTransactionRepository txRepo,
                                    AttendanceRecordRepository attendanceRepo) {
        this.pdfService = pdfService;
        this.alertService = alertService;
        this.chemicalRepo = chemicalRepo;
        this.lotRepo = lotRepo;
        this.txRepo = txRepo;
        this.attendanceRepo = attendanceRepo;
    }

    @GetMapping("/reports/batches/{batchId}/coa.pdf")
    public ResponseEntity<byte[]> downloadCoa(@PathVariable String batchId) {
        byte[] pdf = pdfService.generateCoaPdf(batchId);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"CoA-" + batchId + ".pdf\"")
                .contentType(MediaType.APPLICATION_PDF)
                .body(pdf);
    }

    @GetMapping("/reports/batches/{batchId}/bmr.pdf")
    public ResponseEntity<byte[]> downloadBmr(@PathVariable String batchId) {
        byte[] pdf = pdfService.generateBmrPdf(batchId);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"BMR-" + batchId + ".pdf\"")
                .contentType(MediaType.APPLICATION_PDF)
                .body(pdf);
    }

    @GetMapping("/reports/export/{reportType}.csv")
    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER', 'EMPLOYEE')")
    public ResponseEntity<byte[]> exportReportCsv(@PathVariable String reportType) {
        StringBuilder sb = new StringBuilder();
        switch (reportType.toLowerCase()) {
            case "stock" -> {
                sb.append("ChemicalID,Name,CAS,HSN,Hazard,Stock,Unit,PriceINR,Threshold,Status\n");
                for (Chemical c : chemicalRepo.findAll()) {
                    sb.append(c.getChemicalId()).append(',').append(q(c.getName())).append(',')
                            .append(c.getCasNumber()).append(',').append(c.getHsnCode()).append(',')
                            .append(c.getHazardClass()).append(',').append(c.getStock()).append(',')
                            .append(c.getUnit()).append(',').append(c.getPrice()).append(',')
                            .append(c.getLowStockThreshold()).append(',').append(c.getStatus()).append('\n');
                }
            }
            case "transactions" -> {
                sb.append("InvoiceOrRef,Type,ChemicalID,ChemicalName,LotNumber,Volume,Unit,AmountINR,PerformedBy,BatchRef,Timestamp\n");
                for (TradeTransaction t : txRepo.findAllByOrderByCreatedAtDesc()) {
                    sb.append(q(t.getInvoiceNumber())).append(',').append(t.getTransactionType()).append(',')
                            .append(t.getChemicalId()).append(',').append(q(t.getChemicalName())).append(',')
                            .append(q(t.getLotNumber())).append(',').append(t.getVolume()).append(',')
                            .append(t.getUnit()).append(',').append(t.getTotalAmount()).append(',')
                            .append(q(t.getPerformedBy())).append(',').append(q(t.getReferenceBatchId())).append(',')
                            .append(t.getCreatedAt()).append('\n');
                }
            }
            case "expiry" -> {
                sb.append("LotNumber,ChemicalID,ChemicalName,Supplier,RemainingQty,Unit,ReceivedDate,ExpiryDate,Status\n");
                for (StockLot l : lotRepo.findLotsExpiringOnOrBefore(LocalDate.now().plusYears(5))) {
                    sb.append(q(l.getLotNumber())).append(',').append(l.getChemicalId()).append(',')
                            .append(q(l.getChemicalName())).append(',').append(q(l.getSupplierName())).append(',')
                            .append(l.getRemainingQuantity()).append(',').append(l.getUnit()).append(',')
                            .append(l.getReceivedDate()).append(',').append(l.getExpiryDate()).append(',')
                            .append(l.getStatus()).append('\n');
                }
            }
            case "attendance" -> {
                sb.append("Username,FullName,Role,Shift,WorkDate,PunchIn,PunchOut,WorkedMinutes,Status\n");
                for (AttendanceRecord a : attendanceRepo.findAllByOrderByPunchInTimeDesc()) {
                    sb.append(q(a.getUsername())).append(',').append(q(a.getFullName())).append(',')
                            .append(a.getRole()).append(',').append(q(a.getShiftName())).append(',')
                            .append(a.getWorkDate()).append(',').append(a.getPunchInTime()).append(',')
                            .append(a.getPunchOutTime()).append(',').append(a.getWorkedMinutes()).append(',')
                            .append(a.getStatus()).append('\n');
                }
            }
            default -> throw new IllegalArgumentException("Unsupported report type: " + reportType);
        }

        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"chemtrack-" + reportType + ".csv\"")
                .contentType(MediaType.parseMediaType("text/csv"))
                .body(sb.toString().getBytes(StandardCharsets.UTF_8));
    }

    @GetMapping("/alerts")
    public ResponseEntity<List<AlertNotification>> listAlerts() {
        return ResponseEntity.ok(alertService.getActiveAlerts());
    }

    @PostMapping("/alerts/evaluate")
    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER')")
    public ResponseEntity<Map<String, String>> triggerAlertsNow() {
        alertService.evaluateAlerts();
        return ResponseEntity.ok(Map.of("message", "Alert evaluation completed."));
    }

    @PostMapping("/alerts/{id}/ack")
    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER', 'EMPLOYEE')")
    public ResponseEntity<Void> acknowledgeAlert(@PathVariable Long id) {
        alertService.acknowledgeAlert(id);
        return ResponseEntity.noContent().build();
    }

    private String q(String v) {
        if (v == null) return "\"\"";
        return "\"" + v.replace("\"", "\"\"") + "\"";
    }
}

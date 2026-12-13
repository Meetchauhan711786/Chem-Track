package com.rpindustries.chemtrack.controller;

import com.rpindustries.chemtrack.dto.CreateChemicalRequest;
import com.rpindustries.chemtrack.dto.StockAdjustmentRequest;
import com.rpindustries.chemtrack.dto.TradeResponse;
import com.rpindustries.chemtrack.entity.Chemical;
import com.rpindustries.chemtrack.entity.StockLot;
import com.rpindustries.chemtrack.entity.TradeTransaction;
import com.rpindustries.chemtrack.service.ChemicalService;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

@RestController
@RequestMapping("/api/v1/chemicals")
public class ChemicalController {

    private final ChemicalService chemicalService;

    public ChemicalController(ChemicalService chemicalService) {
        this.chemicalService = chemicalService;
    }

    @GetMapping
    public ResponseEntity<List<Chemical>> listChemicals(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "100") int size) {
        Page<Chemical> result = chemicalService.listChemicals(PageRequest.of(page, size));
        return ResponseEntity.ok(result.getContent());
    }

    @GetMapping("/paged")
    public ResponseEntity<Page<Chemical>> listChemicalsPaged(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return ResponseEntity.ok(chemicalService.listChemicals(PageRequest.of(page, size)));
    }

    @GetMapping("/{chemicalId}")
    public ResponseEntity<Chemical> getChemical(@PathVariable String chemicalId) {
        return ResponseEntity.ok(chemicalService.getByChemicalId(chemicalId));
    }

    @GetMapping("/{chemicalId}/lots")
    public ResponseEntity<List<StockLot>> getChemicalLots(@PathVariable String chemicalId) {
        return ResponseEntity.ok(chemicalService.getLotsForChemical(chemicalId));
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER')")
    public ResponseEntity<Chemical> createChemical(@Valid @RequestBody CreateChemicalRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(chemicalService.createChemical(request));
    }

    @PostMapping("/adjust")
    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER')")
    public ResponseEntity<TradeResponse> adjustStock(@Valid @RequestBody StockAdjustmentRequest request,
                                                     Authentication auth) {
        return ResponseEntity.ok(chemicalService.adjustStock(request, auth.getName()));
    }

    @PostMapping("/{chemicalId}/sds")
    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER')")
    public ResponseEntity<Chemical> uploadSds(@PathVariable String chemicalId,
                                              @RequestParam("file") MultipartFile file) {
        return ResponseEntity.ok(chemicalService.uploadSdsPdf(chemicalId, file));
    }

    @GetMapping("/{chemicalId}/sds")
    public ResponseEntity<byte[]> downloadSds(@PathVariable String chemicalId) {
        byte[] pdf = chemicalService.downloadSdsPdf(chemicalId);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + chemicalId + "-SDS.pdf\"")
                .contentType(MediaType.APPLICATION_PDF)
                .body(pdf);
    }

    @GetMapping("/transactions")
    public ResponseEntity<List<TradeTransaction>> listTransactions(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "50") int size) {
        return ResponseEntity.ok(chemicalService.listTransactions(PageRequest.of(page, size)).getContent());
    }

    @GetMapping("/transactions/paged")
    public ResponseEntity<Page<TradeTransaction>> listTransactionsPaged(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return ResponseEntity.ok(chemicalService.listTransactions(PageRequest.of(page, size)));
    }
}

package com.rpindustries.chemtrack.controller;

import com.rpindustries.chemtrack.dto.AdminMasterDtos;
import com.rpindustries.chemtrack.dto.ProductRequest;
import com.rpindustries.chemtrack.entity.*;
import com.rpindustries.chemtrack.service.InvoiceAndPdfReportService;
import com.rpindustries.chemtrack.service.MasterDataService;
import jakarta.validation.Valid;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1")
public class MasterDataController {

    private final MasterDataService masterService;
    private final InvoiceAndPdfReportService invoiceService;

    public MasterDataController(MasterDataService masterService,
                                InvoiceAndPdfReportService invoiceService) {
        this.masterService = masterService;
        this.invoiceService = invoiceService;
    }

    @GetMapping("/suppliers")
    public ResponseEntity<List<Supplier>> listSuppliers() {
        return ResponseEntity.ok(masterService.listSuppliers());
    }

    @PostMapping("/suppliers")
    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER')")
    public ResponseEntity<Supplier> createSupplier(@Valid @RequestBody AdminMasterDtos.SupplierRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(masterService.createSupplier(request));
    }

    @GetMapping("/customers")
    public ResponseEntity<List<Customer>> listCustomers() {
        return ResponseEntity.ok(masterService.listCustomers());
    }

    @PostMapping("/customers")
    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER')")
    public ResponseEntity<Customer> createCustomer(@Valid @RequestBody AdminMasterDtos.CustomerRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(masterService.createCustomer(request));
    }

    @GetMapping("/products")
    public ResponseEntity<List<Product>> listProducts() {
        return ResponseEntity.ok(masterService.listProducts());
    }

    @PostMapping("/products")
    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER')")
    public ResponseEntity<Product> createProduct(@Valid @RequestBody ProductRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(masterService.createProduct(request));
    }

    @GetMapping("/purchase-orders")
    public ResponseEntity<List<PurchaseOrder>> listPurchaseOrders() {
        return ResponseEntity.ok(masterService.listPurchaseOrders());
    }

    @PostMapping("/purchase-orders")
    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER')")
    public ResponseEntity<PurchaseOrder> createPurchaseOrder(
            @Valid @RequestBody AdminMasterDtos.CreatePoRequest request,
            Authentication auth) {
        return ResponseEntity.status(HttpStatus.CREATED).body(masterService.createPurchaseOrder(request, auth.getName()));
    }

    @PostMapping("/purchase-orders/{id}/receive")
    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER')")
    public ResponseEntity<PurchaseOrder> receiveGoods(
            @PathVariable Long id,
            @Valid @RequestBody AdminMasterDtos.ReceiveGoodsRequest request,
            Authentication auth) {
        return ResponseEntity.ok(masterService.receiveGoods(id, request, auth.getName()));
    }

    @GetMapping("/invoices")
    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER', 'EMPLOYEE')")
    public ResponseEntity<List<Invoice>> listInvoices() {
        return ResponseEntity.ok(invoiceService.listInvoices());
    }

    @GetMapping("/invoices/{id}/pdf")
    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER', 'EMPLOYEE')")
    public ResponseEntity<byte[]> downloadInvoicePdf(@PathVariable Long id) {
        byte[] pdf = invoiceService.generateInvoicePdf(id);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"invoice-" + id + ".pdf\"")
                .contentType(MediaType.APPLICATION_PDF)
                .body(pdf);
    }
}

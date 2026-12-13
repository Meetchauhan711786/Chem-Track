package com.rpindustries.chemtrack;

import com.rpindustries.chemtrack.dto.TradeRequest;
import com.rpindustries.chemtrack.dto.TradeResponse;
import com.rpindustries.chemtrack.entity.*;
import com.rpindustries.chemtrack.exception.InsufficientStockException;
import com.rpindustries.chemtrack.repository.*;
import com.rpindustries.chemtrack.service.AuditService;
import com.rpindustries.chemtrack.service.ChemicalService;
import com.rpindustries.chemtrack.service.InvoiceAndPdfReportService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ChemicalServiceFefoAndBigDecimalTest {

    @Mock private ChemicalRepository chemicalRepository;
    @Mock private StockLotRepository stockLotRepository;
    @Mock private SupplierRepository supplierRepository;
    @Mock private TradeTransactionRepository tradeTransactionRepository;
    @Mock private ProcurementRequestRepository procurementRequestRepository;
    @Mock private PurchaseOrderRepository purchaseOrderRepository;
    @Mock private InvoiceAndPdfReportService invoiceService;
    @Mock private AuditService auditService;

    private ChemicalService chemicalService;

    @BeforeEach
    void setUp() {
        chemicalService = new ChemicalService(
                chemicalRepository, stockLotRepository, supplierRepository,
                tradeTransactionRepository, procurementRequestRepository,
                purchaseOrderRepository, invoiceService, auditService, "./target/test-sds");
    }

    @Test
    void fefoConsumesEarliestExpiryLotFirst_andMaintainsBigDecimalScale() {
        Chemical chem = new Chemical();
        chem.setChemicalId("CHM-101");
        chem.setName("Methanol");
        chem.setUnit("kg");
        chem.setPrice(new BigDecimal("42.345"));
        chem.setStock(new BigDecimal("100.000"));
        chem.setLowStockThreshold(new BigDecimal("20.000"));

        StockLot earlierLot = new StockLot();
        earlierLot.setId(1L);
        earlierLot.setLotNumber("LOT-EARLY");
        earlierLot.setChemicalId("CHM-101");
        earlierLot.setRemainingQuantity(new BigDecimal("40.000"));
        earlierLot.setExpiryDate(LocalDate.now().plusDays(15));
        earlierLot.setStatus(LotStatus.ACTIVE);

        StockLot laterLot = new StockLot();
        laterLot.setId(2L);
        laterLot.setLotNumber("LOT-LATE");
        laterLot.setChemicalId("CHM-101");
        laterLot.setRemainingQuantity(new BigDecimal("60.000"));
        laterLot.setExpiryDate(LocalDate.now().plusDays(120));
        laterLot.setStatus(LotStatus.ACTIVE);

        when(chemicalRepository.findByChemicalIdForUpdate("CHM-101")).thenReturn(Optional.of(chem));
        when(stockLotRepository.findByChemicalIdOrderByExpiryDateAsc("CHM-101")).thenReturn(List.of(earlierLot, laterLot));
        when(stockLotRepository.findConsumableLotsFefoForUpdate(eq("CHM-101"), any(LocalDate.class)))
                .thenReturn(List.of(earlierLot, laterLot));
        when(stockLotRepository.sumActiveNonExpiredStock(eq("CHM-101"), any(LocalDate.class)))
                .thenReturn(new BigDecimal("49.750"));

        Invoice mockInvoice = new Invoice();
        mockInvoice.setInvoiceNumber("INV-2026-00010");
        mockInvoice.setTotalAmount(new BigDecimal("2510.75"));
        when(invoiceService.createSaleInvoice(any(), any(), any(), any(), any(), any())).thenReturn(mockInvoice);

        TradeRequest req = new TradeRequest();
        req.setChemicalId("CHM-101");
        req.setRequestedVolume(new BigDecimal("50.250"));

        TradeResponse res = chemicalService.sellChemical(req, "manager");

        assertEquals("LOT-EARLY", res.getLotNumber());
        assertEquals(0, BigDecimal.ZERO.compareTo(earlierLot.getRemainingQuantity()));
        assertEquals(LotStatus.DEPLETED, earlierLot.getStatus());
        assertEquals(new BigDecimal("49.750"), laterLot.getRemainingQuantity());
        assertEquals(new BigDecimal("49.750"), res.getUpdatedStock());
        assertEquals(3, res.getUpdatedStock().scale());
    }

    @Test
    void expiredLotsAreBlockedAndMarkedExpired() {
        Chemical chem = new Chemical();
        chem.setChemicalId("CHM-999");
        chem.setName("Expired Reagent");
        chem.setUnit("L");
        chem.setStock(new BigDecimal("25.000"));
        chem.setLowStockThreshold(new BigDecimal("10.000"));

        StockLot expired = new StockLot();
        expired.setId(9L);
        expired.setLotNumber("LOT-EXP");
        expired.setChemicalId("CHM-999");
        expired.setRemainingQuantity(new BigDecimal("25.000"));
        expired.setExpiryDate(LocalDate.now().minusDays(2));
        expired.setStatus(LotStatus.ACTIVE);

        when(chemicalRepository.findByChemicalIdForUpdate("CHM-999")).thenReturn(Optional.of(chem));
        when(stockLotRepository.findByChemicalIdOrderByExpiryDateAsc("CHM-999")).thenReturn(List.of(expired));
        when(stockLotRepository.findConsumableLotsFefoForUpdate(eq("CHM-999"), any(LocalDate.class)))
                .thenReturn(List.of());

        TradeRequest req = new TradeRequest();
        req.setChemicalId("CHM-999");
        req.setRequestedVolume(new BigDecimal("5.000"));

        InsufficientStockException ex = assertThrows(
                InsufficientStockException.class,
                () -> chemicalService.sellChemical(req, "manager"));

        assertTrue(ex.getMessage().contains("Expired lots are blocked"));
        assertEquals(LotStatus.EXPIRED, expired.getStatus());
        verify(stockLotRepository).save(expired);
    }
}

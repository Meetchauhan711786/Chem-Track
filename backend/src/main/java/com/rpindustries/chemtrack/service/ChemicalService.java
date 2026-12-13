package com.rpindustries.chemtrack.service;

import com.rpindustries.chemtrack.dto.*;
import com.rpindustries.chemtrack.entity.*;
import com.rpindustries.chemtrack.exception.DuplicateResourceException;
import com.rpindustries.chemtrack.exception.InsufficientStockException;
import com.rpindustries.chemtrack.exception.ResourceNotFoundException;
import com.rpindustries.chemtrack.repository.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Service
public class ChemicalService {

    private final ChemicalRepository chemicalRepository;
    private final StockLotRepository stockLotRepository;
    private final SupplierRepository supplierRepository;
    private final TradeTransactionRepository tradeTransactionRepository;
    private final ProcurementRequestRepository procurementRequestRepository;
    private final PurchaseOrderRepository purchaseOrderRepository;
    private final InvoiceAndPdfReportService invoiceService;
    private final AuditService auditService;
    private final Path sdsStorageDir;

    public ChemicalService(ChemicalRepository chemicalRepository,
                           StockLotRepository stockLotRepository,
                           SupplierRepository supplierRepository,
                           TradeTransactionRepository tradeTransactionRepository,
                           ProcurementRequestRepository procurementRequestRepository,
                           PurchaseOrderRepository purchaseOrderRepository,
                           InvoiceAndPdfReportService invoiceService,
                           AuditService auditService,
                           @Value("${chemtrack.sds.storage-dir:./data/sds}") String sdsDir) {
        this.chemicalRepository = chemicalRepository;
        this.stockLotRepository = stockLotRepository;
        this.supplierRepository = supplierRepository;
        this.tradeTransactionRepository = tradeTransactionRepository;
        this.procurementRequestRepository = procurementRequestRepository;
        this.purchaseOrderRepository = purchaseOrderRepository;
        this.invoiceService = invoiceService;
        this.auditService = auditService;
        this.sdsStorageDir = Paths.get(sdsDir).toAbsolutePath().normalize();
    }

    public static class ConsumedLotSlice {
        private final Long stockLotId;
        private final String lotNumber;
        private final BigDecimal quantityUsed;

        public ConsumedLotSlice(Long stockLotId, String lotNumber, BigDecimal quantityUsed) {
            this.stockLotId = stockLotId;
            this.lotNumber = lotNumber;
            this.quantityUsed = quantityUsed;
        }

        public Long getStockLotId() { return stockLotId; }
        public String getLotNumber() { return lotNumber; }
        public BigDecimal getQuantityUsed() { return quantityUsed; }
    }

    public Page<Chemical> listChemicals(Pageable pageable) {
        return chemicalRepository.findAllByOrderByChemicalIdAsc(pageable);
    }

    public List<Chemical> getAllChemicals() {
        return chemicalRepository.findAll();
    }

    public Chemical getByChemicalId(String chemicalId) {
        return chemicalRepository.findByChemicalId(chemicalId)
                .orElseThrow(() -> new ResourceNotFoundException("Chemical not found: " + chemicalId));
    }

    public List<StockLot> getLotsForChemical(String chemicalId) {
        return stockLotRepository.findByChemicalIdOrderByExpiryDateAsc(chemicalId);
    }

    @Transactional
    public Chemical createChemical(CreateChemicalRequest req) {
        String cleanId = req.getChemicalId().trim().toUpperCase();
        if (chemicalRepository.findByChemicalId(cleanId).isPresent()) {
            throw new DuplicateResourceException("Chemical ID already exists: " + cleanId);
        }

        Chemical chemical = new Chemical();
        chemical.setChemicalId(cleanId);
        chemical.setName(req.getName().trim());
        chemical.setCasNumber(req.getCasNumber().trim());
        chemical.setHsnCode(req.getHsnCode() != null && !req.getHsnCode().isBlank() ? req.getHsnCode().trim() : "2901");
        chemical.setHazardClass(req.getHazardClass());
        chemical.setPrice(req.getPrice().setScale(2, RoundingMode.HALF_UP));
        chemical.setStock(BigDecimal.ZERO.setScale(3, RoundingMode.HALF_UP));
        chemical.setUnit(req.getUnit().trim());
        chemical.setStatus(ChemicalStatus.LOW_STOCK);
        chemical.setLowStockThreshold(req.getLowStockThreshold().setScale(3, RoundingMode.HALF_UP));

        Chemical saved = chemicalRepository.save(chemical);
        auditService.log(AuditAction.CREATE_CHEMICAL, "Chemical", saved.getChemicalId(),
                "Registered new chemical " + saved.getName() + " (initial stock 0 " + saved.getUnit() + ")");
        return saved;
    }

    @Transactional
    public TradeResponse buyChemical(TradeRequest request, String actorUsername) {
        Chemical chemical = chemicalRepository.findByChemicalIdForUpdate(request.getChemicalId())
                .orElseThrow(() -> new ResourceNotFoundException("Chemical not found: " + request.getChemicalId()));

        Supplier supplier = request.getSupplierId() != null
                ? supplierRepository.findById(request.getSupplierId()).orElse(null)
                : null;

        BigDecimal volume = request.getRequestedVolume().setScale(3, RoundingMode.HALF_UP);
        String lotNo = (request.getLotNumber() != null && !request.getLotNumber().isBlank())
                ? request.getLotNumber().trim().toUpperCase()
                : "LOT-" + chemical.getChemicalId() + "-" + UUID.randomUUID().toString().substring(0, 6).toUpperCase();
        LocalDate expiry = request.getExpiryDate() != null ? request.getExpiryDate() : LocalDate.now().plusYears(1);

        StockLot lot = createStockLotInternal(chemical, lotNo, volume, expiry, supplier);
        BigDecimal newStock = syncChemicalStockFromActiveLots(chemical);

        BigDecimal totalAmount = volume.multiply(chemical.getPrice()).setScale(2, RoundingMode.HALF_UP);
        String refNo = "BUY-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();

        TradeTransaction tx = new TradeTransaction();
        tx.setTransactionType(TransactionType.BUY);
        tx.setChemicalId(chemical.getChemicalId());
        tx.setChemicalName(chemical.getName());
        tx.setStockLotId(lot.getId());
        tx.setLotNumber(lot.getLotNumber());
        tx.setVolume(volume);
        tx.setUnit(chemical.getUnit());
        tx.setTotalAmount(totalAmount);
        tx.setInvoiceNumber(refNo);
        tx.setPerformedBy(actorUsername);
        tx.setReason("Direct procurement receipt into lot " + lot.getLotNumber());
        tx.setCreatedAt(LocalDateTime.now());
        tradeTransactionRepository.save(tx);

        auditService.log(AuditAction.PROCUREMENT_BUY, "Chemical", chemical.getChemicalId(),
                "Bought " + volume + " " + chemical.getUnit() + " into lot " + lot.getLotNumber() + " -> Stock: " + newStock);

        return new TradeResponse(
                "Procurement successful",
                "BUY",
                refNo,
                chemical.getChemicalId(),
                chemical.getName(),
                lot.getLotNumber(),
                volume,
                newStock,
                totalAmount,
                tx.getCreatedAt()
        );
    }

    @Transactional
    public StockLot createStockLotInternal(Chemical chemical, String lotNo, BigDecimal volume,
                                           LocalDate expiry, Supplier supplier) {
        if (expiry.isBefore(LocalDate.now())) {
            throw new IllegalArgumentException("Cannot receive an already expired chemical lot (" + expiry + ").");
        }
        StockLot lot = new StockLot();
        lot.setLotNumber(lotNo);
        lot.setChemicalId(chemical.getChemicalId());
        lot.setChemicalName(chemical.getName());
        lot.setSupplierId(supplier != null ? supplier.getId() : null);
        lot.setSupplierName(supplier != null ? supplier.getName() : "Approved Plant Vendor");
        lot.setInitialQuantity(volume);
        lot.setRemainingQuantity(volume);
        lot.setUnit(chemical.getUnit());
        lot.setReceivedDate(LocalDate.now());
        lot.setExpiryDate(expiry);
        lot.setStatus(LotStatus.ACTIVE);
        lot.setCreatedAt(LocalDateTime.now());
        StockLot saved = stockLotRepository.save(lot);

        chemical.setLotNumber(saved.getLotNumber());
        chemical.setExpiryDate(saved.getExpiryDate());
        return saved;
    }

    @Transactional
    public TradeResponse sellChemical(TradeRequest request, String actorUsername) {
        Chemical chemical = chemicalRepository.findByChemicalIdForUpdate(request.getChemicalId())
                .orElseThrow(() -> new ResourceNotFoundException("Chemical not found: " + request.getChemicalId()));

        BigDecimal volume = request.getRequestedVolume().setScale(3, RoundingMode.HALF_UP);
        List<ConsumedLotSlice> slices = deductLotsFefo(chemical, volume);
        BigDecimal newStock = syncChemicalStockFromActiveLots(chemical);

        String primaryLot = slices.isEmpty() ? "-" : slices.get(0).getLotNumber();
        Invoice invoice = invoiceService.createSaleInvoice(
                chemical, primaryLot, volume, request.getCustomerId(), request.getGstType(), actorUsername);

        TradeTransaction tx = new TradeTransaction();
        tx.setTransactionType(TransactionType.SELL);
        tx.setChemicalId(chemical.getChemicalId());
        tx.setChemicalName(chemical.getName());
        tx.setStockLotId(slices.isEmpty() ? null : slices.get(0).getStockLotId());
        tx.setLotNumber(primaryLot);
        tx.setVolume(volume);
        tx.setUnit(chemical.getUnit());
        tx.setTotalAmount(invoice.getTotalAmount());
        tx.setInvoiceNumber(invoice.getInvoiceNumber());
        tx.setPerformedBy(actorUsername);
        tx.setReason("Customer dispatch under GST invoice " + invoice.getInvoiceNumber());
        tx.setCreatedAt(LocalDateTime.now());
        tradeTransactionRepository.save(tx);

        auditService.log(AuditAction.DISTRIBUTION_SELL, "Chemical", chemical.getChemicalId(),
                "Sold " + volume + " " + chemical.getUnit() + " (FEFO lot " + primaryLot + ") -> Stock: " + newStock);

        return new TradeResponse(
                "Dispatch successful",
                "SELL",
                invoice.getInvoiceNumber(),
                chemical.getChemicalId(),
                chemical.getName(),
                primaryLot,
                volume,
                newStock,
                invoice.getTotalAmount(),
                tx.getCreatedAt()
        );
    }

    @Transactional
    public List<ConsumedLotSlice> consumeForProductionBatch(String chemicalId, BigDecimal quantityUsed,
                                                            String batchId, String actorUsername) {
        Chemical chemical = chemicalRepository.findByChemicalIdForUpdate(chemicalId)
                .orElseThrow(() -> new ResourceNotFoundException("Chemical not found: " + chemicalId));

        BigDecimal qty = quantityUsed.setScale(3, RoundingMode.HALF_UP);
        List<ConsumedLotSlice> slices = deductLotsFefo(chemical, qty);
        syncChemicalStockFromActiveLots(chemical);

        for (ConsumedLotSlice slice : slices) {
            TradeTransaction tx = new TradeTransaction();
            tx.setTransactionType(TransactionType.BATCH_USAGE);
            tx.setChemicalId(chemical.getChemicalId());
            tx.setChemicalName(chemical.getName());
            tx.setStockLotId(slice.getStockLotId());
            tx.setLotNumber(slice.getLotNumber());
            tx.setVolume(slice.getQuantityUsed());
            tx.setUnit(chemical.getUnit());
            tx.setTotalAmount(slice.getQuantityUsed().multiply(chemical.getPrice()).setScale(2, RoundingMode.HALF_UP));
            tx.setInvoiceNumber("USE-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase());
            tx.setPerformedBy(actorUsername);
            tx.setReferenceBatchId(batchId);
            tx.setReason("Batch synthesis consumption from lot " + slice.getLotNumber());
            tx.setCreatedAt(LocalDateTime.now());
            tradeTransactionRepository.save(tx);
        }

        return slices;
    }

    @Transactional
    public TradeResponse adjustStock(StockAdjustmentRequest req, String actorUsername) {
        Chemical chemical = chemicalRepository.findByChemicalIdForUpdate(req.getChemicalId())
                .orElseThrow(() -> new ResourceNotFoundException("Chemical not found: " + req.getChemicalId()));

        BigDecimal qty = req.getQuantity().setScale(3, RoundingMode.HALF_UP);
        String lotNo;
        Long lotId;

        if (req.getAdjustmentType() == AdjustmentType.RETURN) {
            lotNo = (req.getLotNumber() != null && !req.getLotNumber().isBlank())
                    ? req.getLotNumber().trim().toUpperCase()
                    : "RET-" + chemical.getChemicalId() + "-" + UUID.randomUUID().toString().substring(0, 5).toUpperCase();
            StockLot lot = createStockLotInternal(chemical, lotNo, qty, LocalDate.now().plusMonths(6), null);
            lotId = lot.getId();
        } else {

            List<ConsumedLotSlice> slices = deductLotsFefo(chemical, qty);
            lotId = slices.get(0).getStockLotId();
            lotNo = slices.get(0).getLotNumber();
        }

        BigDecimal newStock = syncChemicalStockFromActiveLots(chemical);
        String ref = req.getAdjustmentType().name().substring(0, 3) + "-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();

        TradeTransaction tx = new TradeTransaction();
        tx.setTransactionType(TransactionType.valueOf(req.getAdjustmentType().name()));
        tx.setChemicalId(chemical.getChemicalId());
        tx.setChemicalName(chemical.getName());
        tx.setStockLotId(lotId);
        tx.setLotNumber(lotNo);
        tx.setVolume(qty);
        tx.setUnit(chemical.getUnit());
        tx.setTotalAmount(qty.multiply(chemical.getPrice()).setScale(2, RoundingMode.HALF_UP));
        tx.setInvoiceNumber(ref);
        tx.setPerformedBy(actorUsername);
        tx.setReason(req.getReason().trim());
        tx.setCreatedAt(LocalDateTime.now());
        tradeTransactionRepository.save(tx);

        auditService.log(AuditAction.STOCK_ADJUSTMENT, "Chemical", chemical.getChemicalId(),
                req.getAdjustmentType() + " of " + qty + " " + chemical.getUnit() + " (" + req.getReason().trim() + ")");

        return new TradeResponse(
                req.getAdjustmentType() + " recorded",
                req.getAdjustmentType().name(),
                ref,
                chemical.getChemicalId(),
                chemical.getName(),
                lotNo,
                qty,
                newStock,
                tx.getTotalAmount(),
                tx.getCreatedAt()
        );
    }

    private List<ConsumedLotSlice> deductLotsFefo(Chemical chemical, BigDecimal needed) {
        if (chemical.getStatus() == ChemicalStatus.QUARANTINED) {
            throw new IllegalStateException("Chemical " + chemical.getName() + " is QUARANTINED and cannot be issued.");
        }

        LocalDate today = LocalDate.now();

        List<StockLot> allLots = stockLotRepository.findByChemicalIdOrderByExpiryDateAsc(chemical.getChemicalId());
        for (StockLot l : allLots) {
            if (l.getStatus() == LotStatus.ACTIVE && l.getExpiryDate().isBefore(today)) {
                l.setStatus(LotStatus.EXPIRED);
                stockLotRepository.save(l);
            }
        }

        List<StockLot> consumableLots = stockLotRepository.findConsumableLotsFefoForUpdate(chemical.getChemicalId(), today);
        BigDecimal totalAvailable = consumableLots.stream()
                .map(StockLot::getRemainingQuantity)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        if (totalAvailable.compareTo(needed) < 0) {
            boolean hasExpiredStock = allLots.stream()
                    .anyMatch(l -> l.getStatus() == LotStatus.EXPIRED && l.getRemainingQuantity().compareTo(BigDecimal.ZERO) > 0);
            if (hasExpiredStock) {
                throw new InsufficientStockException(
                        "Error: Non-expired available stock (" + totalAvailable + " " + chemical.getUnit()
                                + ") is insufficient. Expired lots are blocked under GMP.");
            }
            throw new InsufficientStockException("Error: Requested quantity exceeds available physical stock.");
        }

        BigDecimal remainingToDeduct = needed;
        List<ConsumedLotSlice> slices = new ArrayList<>();

        for (StockLot lot : consumableLots) {
            if (remainingToDeduct.compareTo(BigDecimal.ZERO) <= 0) break;

            BigDecimal availableInLot = lot.getRemainingQuantity();
            BigDecimal take = availableInLot.min(remainingToDeduct);

            lot.setRemainingQuantity(availableInLot.subtract(take).setScale(3, RoundingMode.HALF_UP));
            if (lot.getRemainingQuantity().compareTo(BigDecimal.ZERO) == 0) {
                lot.setStatus(LotStatus.DEPLETED);
            }
            stockLotRepository.save(lot);

            slices.add(new ConsumedLotSlice(lot.getId(), lot.getLotNumber(), take));
            remainingToDeduct = remainingToDeduct.subtract(take);
        }

        return slices;
    }

    @Transactional
    public BigDecimal syncChemicalStockFromActiveLots(Chemical chemical) {
        BigDecimal activeSum = stockLotRepository.sumActiveNonExpiredStock(chemical.getChemicalId(), LocalDate.now());
        if (activeSum == null) activeSum = BigDecimal.ZERO;
        activeSum = activeSum.setScale(3, RoundingMode.HALF_UP);
        chemical.setStock(activeSum);

        if (activeSum.compareTo(chemical.getLowStockThreshold()) <= 0) {
            chemical.setStatus(ChemicalStatus.LOW_STOCK);
        } else if (chemical.getStatus() == ChemicalStatus.LOW_STOCK || chemical.getStatus() == ChemicalStatus.EXPIRED) {
            chemical.setStatus(ChemicalStatus.APPROVED);
        }
        chemicalRepository.save(chemical);
        return activeSum;
    }

    @Transactional
    public Chemical uploadSdsPdf(String chemicalId, MultipartFile file) {
        Chemical chemical = getByChemicalId(chemicalId);
        if (file == null || file.isEmpty()) {
            throw new IllegalArgumentException("Please choose a PDF file to upload.");
        }
        String originalName = file.getOriginalFilename() != null ? file.getOriginalFilename() : "sds.pdf";
        if (!originalName.toLowerCase().endsWith(".pdf")
                || (file.getContentType() != null && !"application/pdf".equalsIgnoreCase(file.getContentType()))) {
            throw new IllegalArgumentException("Only PDF documents (.pdf) are allowed for SDS/MSDS upload.");
        }
        try {
            byte[] bytes = file.getBytes();
            if (bytes.length < 5 || bytes[0] != '%' || bytes[1] != 'P' || bytes[2] != 'D' || bytes[3] != 'F') {
                throw new IllegalArgumentException("Invalid PDF signature: uploaded file is not a genuine PDF.");
            }
            Files.createDirectories(sdsStorageDir);
            String safeFileName = chemical.getChemicalId() + "-SDS.pdf";
            Path target = sdsStorageDir.resolve(safeFileName).normalize();
            if (!target.startsWith(sdsStorageDir)) {
                throw new IllegalArgumentException("Invalid file path.");
            }
            Files.write(target, bytes);

            chemical.setSdsFileName(originalName);
            chemical.setSdsStoredPath(target.toString());
            Chemical saved = chemicalRepository.save(chemical);

            auditService.log(AuditAction.UPLOAD_SDS, "Chemical", chemical.getChemicalId(),
                    "Uploaded SDS PDF: " + originalName);
            return saved;
        } catch (IOException e) {
            throw new IllegalStateException("Failed to store SDS PDF file.", e);
        }
    }

    public byte[] downloadSdsPdf(String chemicalId) {
        Chemical chemical = getByChemicalId(chemicalId);
        if (chemical.getSdsStoredPath() == null || chemical.getSdsStoredPath().isBlank()) {
            throw new ResourceNotFoundException("No SDS document uploaded for chemical " + chemicalId);
        }
        try {
            Path path = Paths.get(chemical.getSdsStoredPath()).normalize();
            if (!path.startsWith(sdsStorageDir) || !Files.exists(path)) {
                throw new ResourceNotFoundException("SDS file not found on disk.");
            }
            return Files.readAllBytes(path);
        } catch (IOException e) {
            throw new IllegalStateException("Unable to read SDS file.", e);
        }
    }

    @Transactional
    public ProcurementRequest submitPurchaseRequest(ProcurementRequestDto dto, String username, Role role) {
        Chemical chemical = getByChemicalId(dto.getChemicalId());

        ProcurementRequest req = new ProcurementRequest();
        req.setRequestCode("REQ-" + UUID.randomUUID().toString().substring(0, 6).toUpperCase());
        req.setChemicalId(chemical.getChemicalId());
        req.setChemicalName(chemical.getName());
        req.setRequestedVolume(dto.getRequestedVolume().setScale(3, RoundingMode.HALF_UP));
        req.setUnit(chemical.getUnit());
        req.setReason(dto.getReason().trim());
        req.setUrgency(dto.getUrgency() != null ? dto.getUrgency() : UrgencyLevel.NORMAL);
        req.setRequestedByUsername(username);
        req.setRequestedByRole(role);
        req.setStatus(RequestStatus.PENDING);
        req.setCreatedAt(LocalDateTime.now());

        ProcurementRequest saved = procurementRequestRepository.save(req);
        auditService.log(AuditAction.SUBMIT_PURCHASE_REQUEST, "ProcurementRequest", saved.getRequestCode(),
                "Requested " + saved.getRequestedVolume() + " " + saved.getUnit() + " of " + saved.getChemicalName());
        return saved;
    }

    public List<ProcurementRequest> getPurchaseRequests(String username, Role role) {
        if (role == Role.ADMIN || role == Role.MANAGER) {
            return procurementRequestRepository.findAllByOrderByCreatedAtDesc();
        }
        return procurementRequestRepository.findByRequestedByUsernameOrderByCreatedAtDesc(username);
    }

    @Transactional
    public ProcurementRequest approvePurchaseRequest(Long requestId, String managerUsername, String remarks) {
        ProcurementRequest req = procurementRequestRepository.findById(requestId)
                .orElseThrow(() -> new ResourceNotFoundException("Procurement request not found: " + requestId));

        if (req.getStatus() != RequestStatus.PENDING) {
            throw new IllegalStateException("Request has already been reviewed (" + req.getStatus() + ").");
        }

        TradeRequest trade = new TradeRequest();
        trade.setChemicalId(req.getChemicalId());
        trade.setRequestedVolume(req.getRequestedVolume());
        TradeResponse buyResult = buyChemical(trade, managerUsername);

        Chemical chem = getByChemicalId(req.getChemicalId());
        PurchaseOrder po = new PurchaseOrder();
        po.setPoNumber("PO-" + UUID.randomUUID().toString().substring(0, 6).toUpperCase());
        po.setSupplierName("Approved Plant Vendor");
        po.setChemicalId(chem.getChemicalId());
        po.setChemicalName(chem.getName());
        po.setOrderedQuantity(req.getRequestedVolume());
        po.setUnitPrice(chem.getPrice());
        po.setTotalAmount(req.getRequestedVolume().multiply(chem.getPrice()).setScale(2, RoundingMode.HALF_UP));
        po.setUnit(chem.getUnit());
        po.setStatus(PurchaseOrderStatus.RECEIVED);
        po.setSourceRequestCode(req.getRequestCode());
        po.setCreatedByUsername(managerUsername);
        po.setReceivedLotNumber(buyResult.getLotNumber());
        po.setCreatedAt(LocalDateTime.now());
        po.setReceivedAt(LocalDateTime.now());
        purchaseOrderRepository.save(po);

        req.setStatus(RequestStatus.APPROVED);
        req.setReviewedByUsername(managerUsername);
        req.setReviewRemarks(remarks != null && !remarks.isBlank() ? remarks.trim() : "Approved & PO received");
        req.setReviewedAt(LocalDateTime.now());

        ProcurementRequest saved = procurementRequestRepository.save(req);
        auditService.log(AuditAction.APPROVE_PURCHASE_REQUEST, "ProcurementRequest", saved.getRequestCode(),
                "Approved request -> PO " + po.getPoNumber() + " received into lot " + buyResult.getLotNumber());
        return saved;
    }

    @Transactional
    public ProcurementRequest rejectPurchaseRequest(Long requestId, String managerUsername, String remarks) {
        ProcurementRequest req = procurementRequestRepository.findById(requestId)
                .orElseThrow(() -> new ResourceNotFoundException("Procurement request not found: " + requestId));

        if (req.getStatus() != RequestStatus.PENDING) {
            throw new IllegalStateException("Request has already been reviewed (" + req.getStatus() + ").");
        }
        if (remarks == null || remarks.isBlank()) {
            throw new IllegalArgumentException("Rejection reason / remarks are required.");
        }

        req.setStatus(RequestStatus.REJECTED);
        req.setReviewedByUsername(managerUsername);
        req.setReviewRemarks(remarks.trim());
        req.setReviewedAt(LocalDateTime.now());

        ProcurementRequest saved = procurementRequestRepository.save(req);
        auditService.log(AuditAction.REJECT_PURCHASE_REQUEST, "ProcurementRequest", saved.getRequestCode(),
                "Rejected request: " + saved.getReviewRemarks());
        return saved;
    }

    public Page<TradeTransaction> listTransactions(Pageable pageable) {
        return tradeTransactionRepository.findAllByOrderByCreatedAtDesc(pageable);
    }

    public List<TradeTransaction> getRecentTransactions() {
        return tradeTransactionRepository.findAllByOrderByCreatedAtDesc();
    }
}

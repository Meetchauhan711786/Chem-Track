package com.rpindustries.chemtrack.service;

import com.rpindustries.chemtrack.dto.*;
import com.rpindustries.chemtrack.entity.*;
import com.rpindustries.chemtrack.exception.DuplicateResourceException;
import com.rpindustries.chemtrack.exception.ResourceNotFoundException;
import com.rpindustries.chemtrack.repository.*;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Arrays;
import java.util.List;

@Service
public class ProductionBatchService {

    private final ProductionBatchRepository batchRepository;
    private final BatchChemicalUsageRepository usageRepository;
    private final ProductRepository productRepository;
    private final QcInspectionRepository qcRepository;
    private final ChemicalRepository chemicalRepository;
    private final ChemicalService chemicalService;
    private final AuditService auditService;

    public ProductionBatchService(ProductionBatchRepository batchRepository,
                                  BatchChemicalUsageRepository usageRepository,
                                  ProductRepository productRepository,
                                  QcInspectionRepository qcRepository,
                                  ChemicalRepository chemicalRepository,
                                  ChemicalService chemicalService,
                                  AuditService auditService) {
        this.batchRepository = batchRepository;
        this.usageRepository = usageRepository;
        this.productRepository = productRepository;
        this.qcRepository = qcRepository;
        this.chemicalRepository = chemicalRepository;
        this.chemicalService = chemicalService;
        this.auditService = auditService;
    }

    public Page<ProductionBatch> listBatches(Pageable pageable) {
        return batchRepository.findAllByOrderByCreatedAtDesc(pageable);
    }

    public List<ProductionBatch> getAllBatches() {
        return batchRepository.findAllByOrderByCreatedAtDesc();
    }

    public BatchDetailDto getBatchDetails(String batchId) {
        ProductionBatch batch = batchRepository.findByBatchId(batchId)
                .orElseThrow(() -> new ResourceNotFoundException("Batch not found: " + batchId));
        List<BatchChemicalUsage> usages = usageRepository.findByBatchIdOrderByUsedAtDesc(batchId);
        QcInspection qc = qcRepository.findByBatchId(batchId).orElse(null);
        return new BatchDetailDto(batch, usages, qc);
    }

    @Transactional
    public ProductionBatch registerBatch(BatchRequest request, String actorUsername, Role actorRole) {
        String cleanBatchId = request.getBatchId().trim();
        if (batchRepository.findByBatchId(cleanBatchId).isPresent()) {
            throw new DuplicateResourceException("Batch ID already exists: " + cleanBatchId);
        }

        Product product = null;
        if (request.getProductId() != null) {
            product = productRepository.findById(request.getProductId())
                    .orElseThrow(() -> new ResourceNotFoundException("Product not found: " + request.getProductId()));
        } else if (request.getChemicalName() != null && !request.getChemicalName().isBlank()) {
            product = productRepository.findByNameIgnoreCase(request.getChemicalName().trim()).orElse(null);
        }

        String resolvedName = product != null
                ? product.getName()
                : (request.getChemicalName() != null ? request.getChemicalName().trim() : null);

        if (resolvedName == null || resolvedName.isBlank()) {
            throw new IllegalArgumentException("Either productId or chemicalName must be provided.");
        }

        BatchStatus requestedStatus = request.getInitialStatus() != null ? request.getInitialStatus() : BatchStatus.IN_TESTING;
        if (actorRole != Role.ADMIN && actorRole != Role.MANAGER && requestedStatus == BatchStatus.APPROVED) {
            requestedStatus = BatchStatus.IN_TESTING;
        }

        ProductionBatch batch = new ProductionBatch();
        batch.setBatchId(cleanBatchId);
        batch.setProductId(product != null ? product.getId() : null);
        batch.setProductCode(product != null ? product.getProductCode() : null);
        batch.setChemicalName(resolvedName);
        batch.setQuantity(request.getQuantity().setScale(3, RoundingMode.HALF_UP));
        batch.setUnit(product != null ? product.getUnit()
                : (request.getUnit() != null && !request.getUnit().isBlank() ? request.getUnit() : "kg"));
        batch.setQcStatus(requestedStatus);
        batch.setCreatedByUsername(actorUsername);
        if (requestedStatus == BatchStatus.APPROVED) {
            batch.setApprovedByManager(actorUsername);
        }
        batch.setCreatedAt(LocalDateTime.now());

        ProductionBatch saved = batchRepository.save(batch);

        if (Boolean.TRUE.equals(request.getUseProductBom()) && product != null
                && (request.getChemicalUsages() == null || request.getChemicalUsages().isEmpty())) {
            BigDecimal scale = saved.getQuantity().divide(product.getStandardBatchSize(), 6, RoundingMode.HALF_UP);
            for (ProductBomItem bomItem : product.getBomItems()) {
                BatchChemicalUsageRequest autoReq = new BatchChemicalUsageRequest();
                autoReq.setChemicalId(bomItem.getChemicalId());
                autoReq.setQuantityUsed(bomItem.getStandardQuantity().multiply(scale).setScale(3, RoundingMode.HALF_UP));
                recordChemicalUsageInternal(saved.getBatchId(), autoReq, actorUsername);
            }
        } else if (request.getChemicalUsages() != null) {
            for (BatchChemicalUsageRequest usageReq : request.getChemicalUsages()) {
                recordChemicalUsageInternal(saved.getBatchId(), usageReq, actorUsername);
            }
        }

        recalculateBatchYield(saved);

        if (saved.getQcStatus() == BatchStatus.IN_TESTING) {
            QcInspection qc = new QcInspection();
            qc.setBatchId(saved.getBatchId());
            qc.setChemicalName(saved.getChemicalName());
            qc.setTestProtocol("Purity, Moisture & pH Verification Protocol");
            qc.setScheduledDate(LocalDate.now().plusDays(1).format(DateTimeFormatter.ofPattern("MMM dd, yyyy")));
            qc.setStatus(QcStatus.PENDING_SAMPLING);
            qcRepository.save(qc);
        }

        auditService.log(AuditAction.CREATE_BATCH, "ProductionBatch", saved.getBatchId(),
                "Registered API batch " + saved.getChemicalName() + " (" + saved.getQuantity() + " " + saved.getUnit() + ")");

        return saved;
    }

    @Transactional
    public List<BatchChemicalUsage> logChemicalUsage(String batchId, BatchChemicalUsageRequest req, String actorUsername) {
        ProductionBatch batch = batchRepository.findByBatchId(batchId)
                .orElseThrow(() -> new ResourceNotFoundException("Batch not found: " + batchId));

        if (batch.getQcStatus() == BatchStatus.APPROVED || batch.getQcStatus() == BatchStatus.REJECTED) {
            throw new IllegalStateException("Cannot log chemical usage on a finalized batch (" + batch.getQcStatus() + ").");
        }

        List<BatchChemicalUsage> savedUsages = recordChemicalUsageInternal(batchId, req, actorUsername);
        recalculateBatchYield(batch);

        auditService.log(AuditAction.LOG_BATCH_CHEMICAL_USAGE, "ProductionBatch", batchId,
                "Consumed " + req.getQuantityUsed() + " of " + req.getChemicalId() + " (FEFO lot allocated)");
        return savedUsages;
    }

    private List<BatchChemicalUsage> recordChemicalUsageInternal(String batchId, BatchChemicalUsageRequest req, String actorUsername) {
        List<ChemicalService.ConsumedLotSlice> slices = chemicalService.consumeForProductionBatch(
                req.getChemicalId(), req.getQuantityUsed(), batchId, actorUsername);
        Chemical chem = chemicalService.getByChemicalId(req.getChemicalId());

        return slices.stream().map(slice -> {
            BatchChemicalUsage usage = new BatchChemicalUsage();
            usage.setBatchId(batchId);
            usage.setChemicalId(chem.getChemicalId());
            usage.setChemicalName(chem.getName());
            usage.setStockLotId(slice.getStockLotId());
            usage.setLotNumber(slice.getLotNumber());
            usage.setQuantityUsed(slice.getQuantityUsed());
            usage.setUnit(chem.getUnit());
            usage.setLoggedByUsername(actorUsername);
            usage.setUsedAt(LocalDateTime.now());
            return usageRepository.save(usage);
        }).toList();
    }

    private void recalculateBatchYield(ProductionBatch batch) {
        List<BatchChemicalUsage> usages = usageRepository.findByBatchIdOrderByUsedAtDesc(batch.getBatchId());
        if (usages.isEmpty()) {
            return;
        }
        BigDecimal totalInput = usages.stream()
                .map(BatchChemicalUsage::getQuantityUsed)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        if (totalInput.compareTo(BigDecimal.ZERO) > 0) {
            BigDecimal yield = batch.getQuantity()
                    .multiply(new BigDecimal("100"))
                    .divide(totalInput, 2, RoundingMode.HALF_UP);
            if (yield.compareTo(new BigDecimal("100.00")) > 0) {
                yield = new BigDecimal("100.00");
            }
            batch.setYieldPercentage(yield);
            batchRepository.save(batch);
        }
    }

    public DashboardSummaryDto getDashboardSummary() {
        long totalBatches = batchRepository.count();
        long pendingQc = qcRepository.countByStatusNotIn(Arrays.asList(QcStatus.PASSED, QcStatus.FAILED));
        long lowStockBatches = batchRepository.countByQcStatus(BatchStatus.LOW_STOCK);
        long lowOrExpiredChemicals = chemicalRepository.countLowOrExpired(ChemicalStatus.EXPIRED);

        return new DashboardSummaryDto(
                totalBatches,
                pendingQc,
                lowStockBatches + lowOrExpiredChemicals,
                "Online"
        );
    }
}

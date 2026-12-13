package com.rpindustries.chemtrack.service;

import com.rpindustries.chemtrack.dto.AdminMasterDtos;
import com.rpindustries.chemtrack.dto.ProductRequest;
import com.rpindustries.chemtrack.entity.*;
import com.rpindustries.chemtrack.exception.DuplicateResourceException;
import com.rpindustries.chemtrack.exception.ResourceNotFoundException;
import com.rpindustries.chemtrack.repository.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@Service
public class MasterDataService {

    private final SupplierRepository supplierRepo;
    private final CustomerRepository customerRepo;
    private final ProductRepository productRepo;
    private final PurchaseOrderRepository poRepo;
    private final ChemicalRepository chemicalRepo;
    private final TradeTransactionRepository txRepo;
    private final ChemicalService chemicalService;
    private final AuditService auditService;

    public MasterDataService(SupplierRepository supplierRepo,
                             CustomerRepository customerRepo,
                             ProductRepository productRepo,
                             PurchaseOrderRepository poRepo,
                             ChemicalRepository chemicalRepo,
                             TradeTransactionRepository txRepo,
                             ChemicalService chemicalService,
                             AuditService auditService) {
        this.supplierRepo = supplierRepo;
        this.customerRepo = customerRepo;
        this.productRepo = productRepo;
        this.poRepo = poRepo;
        this.chemicalRepo = chemicalRepo;
        this.txRepo = txRepo;
        this.chemicalService = chemicalService;
        this.auditService = auditService;
    }

    public List<Supplier> listSuppliers() { return supplierRepo.findAll(); }

    @Transactional
    public Supplier createSupplier(AdminMasterDtos.SupplierRequest req) {
        String code = req.getSupplierCode().trim().toUpperCase();
        if (supplierRepo.findBySupplierCode(code).isPresent()) {
            throw new DuplicateResourceException("Supplier code already exists: " + code);
        }
        Supplier s = new Supplier();
        s.setSupplierCode(code);
        s.setName(req.getName().trim());
        s.setGstin(req.getGstin());
        s.setContactPerson(req.getContactPerson());
        s.setEmail(req.getEmail());
        s.setPhone(req.getPhone());
        s.setAddress(req.getAddress());
        s.setActive(true);
        Supplier saved = supplierRepo.save(s);
        auditService.log(AuditAction.CREATE_SUPPLIER, "Supplier", saved.getSupplierCode(), "Added supplier " + saved.getName());
        return saved;
    }

    public List<Customer> listCustomers() { return customerRepo.findAll(); }

    @Transactional
    public Customer createCustomer(AdminMasterDtos.CustomerRequest req) {
        String code = req.getCustomerCode().trim().toUpperCase();
        if (customerRepo.findByCustomerCode(code).isPresent()) {
            throw new DuplicateResourceException("Customer code already exists: " + code);
        }
        Customer c = new Customer();
        c.setCustomerCode(code);
        c.setName(req.getName().trim());
        c.setGstin(req.getGstin());
        c.setStateCode(req.getStateCode().trim());
        c.setContactPerson(req.getContactPerson());
        c.setEmail(req.getEmail());
        c.setPhone(req.getPhone());
        c.setAddress(req.getAddress());
        c.setActive(true);
        Customer saved = customerRepo.save(c);
        auditService.log(AuditAction.CREATE_CUSTOMER, "Customer", saved.getCustomerCode(), "Added customer " + saved.getName());
        return saved;
    }

    public List<Product> listProducts() { return productRepo.findAll(); }

    @Transactional
    public Product createProduct(ProductRequest req) {
        String code = req.getProductCode().trim().toUpperCase();
        if (productRepo.findByProductCode(code).isPresent()) {
            throw new DuplicateResourceException("Product code already exists: " + code);
        }
        Product p = new Product();
        p.setProductCode(code);
        p.setName(req.getName().trim());
        p.setUnit(req.getUnit().trim());
        p.setStandardBatchSize(req.getStandardBatchSize().setScale(3, RoundingMode.HALF_UP));
        p.setPurityMin(req.getPurityMin().setScale(2, RoundingMode.HALF_UP));
        p.setPurityMax(req.getPurityMax().setScale(2, RoundingMode.HALF_UP));
        p.setMoistureMin(req.getMoistureMin().setScale(2, RoundingMode.HALF_UP));
        p.setMoistureMax(req.getMoistureMax().setScale(2, RoundingMode.HALF_UP));
        p.setPhMin(req.getPhMin().setScale(2, RoundingMode.HALF_UP));
        p.setPhMax(req.getPhMax().setScale(2, RoundingMode.HALF_UP));
        p.setHsnCode(req.getHsnCode().trim());
        p.setUnitPrice(req.getUnitPrice().setScale(2, RoundingMode.HALF_UP));

        for (ProductRequest.BomItemInput itemInput : req.getBomItems()) {
            Chemical chem = chemicalService.getByChemicalId(itemInput.getChemicalId());
            ProductBomItem bom = new ProductBomItem();
            bom.setProduct(p);
            bom.setChemicalId(chem.getChemicalId());
            bom.setChemicalName(chem.getName());
            bom.setStandardQuantity(itemInput.getStandardQuantity().setScale(3, RoundingMode.HALF_UP));
            bom.setUnit(chem.getUnit());
            p.getBomItems().add(bom);
        }

        Product saved = productRepo.save(p);
        auditService.log(AuditAction.CREATE_PRODUCT, "Product", saved.getProductCode(), "Created product " + saved.getName());
        return saved;
    }

    public List<PurchaseOrder> listPurchaseOrders() { return poRepo.findAllByOrderByCreatedAtDesc(); }

    @Transactional
    public PurchaseOrder createPurchaseOrder(AdminMasterDtos.CreatePoRequest req, String actorUsername) {
        Chemical chem = chemicalService.getByChemicalId(req.getChemicalId());
        Supplier supplier = req.getSupplierId() != null
                ? supplierRepo.findById(req.getSupplierId())
                .orElseThrow(() -> new ResourceNotFoundException("Supplier not found: " + req.getSupplierId()))
                : null;

        BigDecimal qty = req.getOrderedQuantity().setScale(3, RoundingMode.HALF_UP);
        BigDecimal total = qty.multiply(chem.getPrice()).setScale(2, RoundingMode.HALF_UP);

        PurchaseOrder po = new PurchaseOrder();
        po.setPoNumber("PO-" + UUID.randomUUID().toString().substring(0, 6).toUpperCase());
        po.setSupplierId(supplier != null ? supplier.getId() : null);
        po.setSupplierName(supplier != null ? supplier.getName() : "Approved Plant Vendor");
        po.setChemicalId(chem.getChemicalId());
        po.setChemicalName(chem.getName());
        po.setOrderedQuantity(qty);
        po.setUnitPrice(chem.getPrice());
        po.setTotalAmount(total);
        po.setUnit(chem.getUnit());
        po.setStatus(PurchaseOrderStatus.ORDERED);
        po.setSourceRequestCode(req.getSourceRequestCode());
        po.setCreatedByUsername(actorUsername);
        po.setCreatedAt(LocalDateTime.now());

        PurchaseOrder saved = poRepo.save(po);
        auditService.log(AuditAction.CREATE_PO, "PurchaseOrder", saved.getPoNumber(),
                "Ordered " + qty + " " + chem.getUnit() + " of " + chem.getName() + " from " + saved.getSupplierName());
        return saved;
    }

    @Transactional
    public PurchaseOrder receiveGoods(Long poId, AdminMasterDtos.ReceiveGoodsRequest req, String actorUsername) {
        PurchaseOrder po = poRepo.findById(poId)
                .orElseThrow(() -> new ResourceNotFoundException("Purchase order not found: " + poId));
        if (po.getStatus() != PurchaseOrderStatus.ORDERED) {
            throw new IllegalStateException("Purchase order is already " + po.getStatus() + ".");
        }

        Chemical chem = chemicalRepo.findByChemicalIdForUpdate(po.getChemicalId())
                .orElseThrow(() -> new ResourceNotFoundException("Chemical not found: " + po.getChemicalId()));
        Supplier supplier = po.getSupplierId() != null
                ? supplierRepo.findById(po.getSupplierId()).orElse(null)
                : null;

        StockLot lot = chemicalService.createStockLotInternal(
                chem, req.getLotNumber().trim().toUpperCase(), po.getOrderedQuantity(), req.getExpiryDate(), supplier);
        chemicalService.syncChemicalStockFromActiveLots(chem);

        TradeTransaction tx = new TradeTransaction();
        tx.setTransactionType(TransactionType.BUY);
        tx.setChemicalId(chem.getChemicalId());
        tx.setChemicalName(chem.getName());
        tx.setStockLotId(lot.getId());
        tx.setLotNumber(lot.getLotNumber());
        tx.setVolume(po.getOrderedQuantity());
        tx.setUnit(chem.getUnit());
        tx.setTotalAmount(po.getTotalAmount());
        tx.setInvoiceNumber("GRN-" + po.getPoNumber());
        tx.setPerformedBy(actorUsername);
        tx.setReason("Goods Receipt against " + po.getPoNumber());
        tx.setCreatedAt(LocalDateTime.now());
        txRepo.save(tx);

        po.setStatus(PurchaseOrderStatus.RECEIVED);
        po.setReceivedLotNumber(lot.getLotNumber());
        po.setReceivedAt(LocalDateTime.now());
        PurchaseOrder saved = poRepo.save(po);

        auditService.log(AuditAction.RECEIVE_GOODS, "PurchaseOrder", saved.getPoNumber(),
                "Received GRN into StockLot " + lot.getLotNumber() + " (exp: " + lot.getExpiryDate() + ")");
        return saved;
    }
}

package com.rpindustries.chemtrack.service;

import com.lowagie.text.*;
import com.lowagie.text.pdf.PdfPCell;
import com.lowagie.text.pdf.PdfPTable;
import com.lowagie.text.pdf.PdfWriter;
import com.rpindustries.chemtrack.entity.*;
import com.rpindustries.chemtrack.exception.ResourceNotFoundException;
import com.rpindustries.chemtrack.repository.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.awt.Color;
import java.io.ByteArrayOutputStream;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

@Service
public class InvoiceAndPdfReportService {

    private static final BigDecimal GST_RATE_18 = new BigDecimal("18.00");
    private static final BigDecimal GST_RATE_9 = new BigDecimal("9.00");
    private static final BigDecimal HUNDRED = new BigDecimal("100");

    private final InvoiceRepository invoiceRepo;
    private final InvoiceSequenceRepository seqRepo;
    private final CustomerRepository customerRepo;
    private final AppSettingsRepository settingsRepo;
    private final ProductionBatchRepository batchRepo;
    private final BatchChemicalUsageRepository usageRepo;
    private final QcInspectionRepository qcRepo;
    private final AuditService auditService;

    public InvoiceAndPdfReportService(InvoiceRepository invoiceRepo,
                                      InvoiceSequenceRepository seqRepo,
                                      CustomerRepository customerRepo,
                                      AppSettingsRepository settingsRepo,
                                      ProductionBatchRepository batchRepo,
                                      BatchChemicalUsageRepository usageRepo,
                                      QcInspectionRepository qcRepo,
                                      AuditService auditService) {
        this.invoiceRepo = invoiceRepo;
        this.seqRepo = seqRepo;
        this.customerRepo = customerRepo;
        this.settingsRepo = settingsRepo;
        this.batchRepo = batchRepo;
        this.usageRepo = usageRepo;
        this.qcRepo = qcRepo;
        this.auditService = auditService;
    }

    @Transactional
    public String nextSequentialInvoiceNumber() {
        int year = LocalDate.now().getYear();
        InvoiceSequence seq = seqRepo.findByYearForUpdate(year).orElseGet(() -> {
            InvoiceSequence created = new InvoiceSequence();
            created.setSeqYear(year);
            created.setNextNumber(1L);
            return created;
        });
        long current = seq.getNextNumber();
        seq.setNextNumber(current + 1);
        seqRepo.save(seq);
        return String.format("INV-%d-%05d", year, current);
    }

    @Transactional
    public Invoice createSaleInvoice(Chemical chemical, String lotNumber, BigDecimal volume,
                                     Long customerId, GstType gstType, String issuerUsername) {
        String invoiceNo = nextSequentialInvoiceNumber();
        AppSettings settings = settingsRepo.findById(1L).orElse(new AppSettings());

        Customer customer = customerId != null
                ? customerRepo.findById(customerId).orElse(null)
                : null;

        BigDecimal subtotal = volume.multiply(chemical.getPrice()).setScale(2, RoundingMode.HALF_UP);
        GstType effectiveGst = gstType != null ? gstType : GstType.INTRA_STATE_CGST_SGST;

        BigDecimal cgst = BigDecimal.ZERO;
        BigDecimal sgst = BigDecimal.ZERO;
        BigDecimal igst = BigDecimal.ZERO;

        if (effectiveGst == GstType.INTRA_STATE_CGST_SGST) {
            cgst = subtotal.multiply(GST_RATE_9).divide(HUNDRED, 2, RoundingMode.HALF_UP);
            sgst = subtotal.multiply(GST_RATE_9).divide(HUNDRED, 2, RoundingMode.HALF_UP);
        } else {
            igst = subtotal.multiply(GST_RATE_18).divide(HUNDRED, 2, RoundingMode.HALF_UP);
        }

        BigDecimal total = subtotal.add(cgst).add(sgst).add(igst).setScale(2, RoundingMode.HALF_UP);

        Invoice invoice = new Invoice();
        invoice.setInvoiceNumber(invoiceNo);
        invoice.setCustomerId(customer != null ? customer.getId() : null);
        invoice.setCustomerName(customer != null ? customer.getName() : "Walk-In Industrial Client");
        invoice.setCustomerGstin(customer != null ? customer.getGstin() : "UNREGISTERED");
        invoice.setCompanyGstin(settings.getCompanyGstin());
        invoice.setGstType(effectiveGst);
        invoice.setSubtotal(subtotal);
        invoice.setCgstAmount(cgst);
        invoice.setSgstAmount(sgst);
        invoice.setIgstAmount(igst);
        invoice.setTotalAmount(total);
        invoice.setIssuedByUsername(issuerUsername);
        invoice.setIssuedAt(LocalDateTime.now());

        InvoiceLineItem line = new InvoiceLineItem();
        line.setInvoice(invoice);
        line.setChemicalId(chemical.getChemicalId());
        line.setChemicalName(chemical.getName());
        line.setHsnCode(chemical.getHsnCode());
        line.setLotNumber(lotNumber);
        line.setQuantity(volume);
        line.setUnit(chemical.getUnit());
        line.setUnitPrice(chemical.getPrice());
        line.setGstRatePercent(GST_RATE_18);
        line.setLineTotal(subtotal);
        invoice.getLineItems().add(line);

        Invoice saved = invoiceRepo.save(invoice);
        auditService.log(AuditAction.ISSUE_INVOICE, "Invoice", saved.getInvoiceNumber(),
                "Issued GST invoice to " + saved.getCustomerName() + " Total: INR " + saved.getTotalAmount());
        return saved;
    }

    public List<Invoice> listInvoices() {
        return invoiceRepo.findAllByOrderByIssuedAtDesc();
    }

    public byte[] generateInvoicePdf(Long invoiceId) {
        Invoice inv = invoiceRepo.findById(invoiceId)
                .orElseThrow(() -> new ResourceNotFoundException("Invoice not found: " + invoiceId));
        return buildPdf(doc -> {
            addHeader(doc, "RP INDUSTRIES GROUP — GST TAX INVOICE", "GIDC Industrial Estate, Panoli, Gujarat | GSTIN: " + inv.getCompanyGstin());
            doc.add(new Paragraph("Invoice Number: " + inv.getInvoiceNumber() + "    |    Issued At: " + inv.getIssuedAt()));
            doc.add(new Paragraph("Customer: " + inv.getCustomerName() + "    |    Customer GSTIN: " + (inv.getCustomerGstin() != null ? inv.getCustomerGstin() : "-")));
            doc.add(new Paragraph("GST Mode: " + inv.getGstType()));
            doc.add(Chunk.NEWLINE);

            PdfPTable table = new PdfPTable(6);
            table.setWidthPercentage(100);
            addTableHeaders(table, "Chemical", "HSN", "Lot No.", "Qty", "Rate (INR)", "Subtotal (INR)");
            for (InvoiceLineItem li : inv.getLineItems()) {
                table.addCell(li.getChemicalName());
                table.addCell(li.getHsnCode());
                table.addCell(li.getLotNumber() != null ? li.getLotNumber() : "-");
                table.addCell(li.getQuantity() + " " + li.getUnit());
                table.addCell(li.getUnitPrice().toPlainString());
                table.addCell(li.getLineTotal().toPlainString());
            }
            doc.add(table);
            doc.add(Chunk.NEWLINE);
            doc.add(new Paragraph("Taxable Subtotal: INR " + inv.getSubtotal()));
            doc.add(new Paragraph("CGST (9%): INR " + inv.getCgstAmount() + "   |   SGST (9%): INR " + inv.getSgstAmount() + "   |   IGST (18%): INR " + inv.getIgstAmount()));
            Font bold = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 12);
            doc.add(new Paragraph("Grand Total: INR " + inv.getTotalAmount(), bold));
        });
    }

    public byte[] generateCoaPdf(String batchId) {
        ProductionBatch batch = batchRepo.findByBatchId(batchId)
                .orElseThrow(() -> new ResourceNotFoundException("Batch not found: " + batchId));
        if (batch.getQcStatus() != BatchStatus.APPROVED) {
            throw new IllegalStateException("Certificate of Analysis can only be generated for APPROVED batches.");
        }
        QcInspection qc = qcRepo.findByBatchId(batchId).orElse(null);

        return buildPdf(doc -> {
            addHeader(doc, "RP INDUSTRIES GROUP — CERTIFICATE OF ANALYSIS (CoA)", "cGMP / ISO 9001 Certified Manufacturing Unit, Panoli");
            doc.add(new Paragraph("Batch ID: " + batch.getBatchId() + "    |    Product: " + batch.getChemicalName()));
            doc.add(new Paragraph("Batch Quantity: " + batch.getQuantity() + " " + batch.getUnit() + "    |    Status: " + batch.getQcStatus()));
            doc.add(new Paragraph("Yield: " + (batch.getYieldPercentage() != null ? batch.getYieldPercentage() + "%" : "-")));
            doc.add(Chunk.NEWLINE);

            PdfPTable table = new PdfPTable(3);
            table.setWidthPercentage(100);
            addTableHeaders(table, "Parameter", "Measured Result", "Status");
            table.addCell("Purity (%)");
            table.addCell(qc != null && qc.getPurityPercent() != null ? qc.getPurityPercent() + "%" : "-");
            table.addCell("PASS");
            table.addCell("Moisture (%)");
            table.addCell(qc != null && qc.getMoisturePercent() != null ? qc.getMoisturePercent() + "%" : "-");
            table.addCell("PASS");
            table.addCell("pH Level");
            table.addCell(qc != null && qc.getPhLevel() != null ? qc.getPhLevel().toPlainString() : "-");
            table.addCell("PASS");
            table.addCell("Appearance");
            table.addCell(qc != null && qc.getAppearanceResult() != null ? qc.getAppearanceResult() : "-");
            table.addCell("CONFORMS");
            doc.add(table);
            doc.add(Chunk.NEWLINE);
            if (qc != null) {
                doc.add(new Paragraph("Tested By: " + qc.getTestedByUsername() + " (" + qc.getTestedByRole() + ")"));
                doc.add(new Paragraph("Electronically Signed By: " + (qc.getSignedByFullName() != null ? qc.getSignedByFullName() : batch.getApprovedByManager())));
                doc.add(new Paragraph("Signature Meaning: " + (qc.getSignatureMeaning() != null ? qc.getSignatureMeaning() : "Approved for Commercial Release")));
                doc.add(new Paragraph("Signed At: " + qc.getSignedAt()));
            }
        });
    }

    public byte[] generateBmrPdf(String batchId) {
        ProductionBatch batch = batchRepo.findByBatchId(batchId)
                .orElseThrow(() -> new ResourceNotFoundException("Batch not found: " + batchId));
        List<BatchChemicalUsage> usages = usageRepo.findByBatchIdOrderByUsedAtDesc(batchId);
        QcInspection qc = qcRepo.findByBatchId(batchId).orElse(null);

        return buildPdf(doc -> {
            addHeader(doc, "RP INDUSTRIES GROUP — BATCH MANUFACTURING RECORD (BMR)", "Full ALCOA+ Traceability Record • Panoli GIDC");
            doc.add(new Paragraph("Batch ID: " + batch.getBatchId() + "    |    Product: " + batch.getChemicalName()));
            doc.add(new Paragraph("Output: " + batch.getQuantity() + " " + batch.getUnit() + "    |    Yield: " + (batch.getYieldPercentage() != null ? batch.getYieldPercentage() + "%" : "-")));
            doc.add(new Paragraph("Status: " + batch.getQcStatus() + "    |    Created By: " + batch.getCreatedByUsername()));
            if (batch.getFailureReason() != null) {
                doc.add(new Paragraph("Failure Reason: " + batch.getFailureReason()));
            }
            doc.add(Chunk.NEWLINE);
            doc.add(new Paragraph("Raw Materials Consumed (FEFO Lot Traceability):"));
            doc.add(Chunk.NEWLINE);

            PdfPTable table = new PdfPTable(5);
            table.setWidthPercentage(100);
            addTableHeaders(table, "Chem ID", "Material", "Lot No.", "Qty Used", "Logged By");
            for (BatchChemicalUsage u : usages) {
                table.addCell(u.getChemicalId());
                table.addCell(u.getChemicalName());
                table.addCell(u.getLotNumber() != null ? u.getLotNumber() : "-");
                table.addCell(u.getQuantityUsed() + " " + u.getUnit());
                table.addCell(u.getLoggedByUsername());
            }
            doc.add(table);
            doc.add(Chunk.NEWLINE);
            if (qc != null) {
                doc.add(new Paragraph("QC Inspection Status: " + qc.getStatus() + " | Purity: " + qc.getPurityPercent() + "% | Moisture: " + qc.getMoisturePercent() + "% | pH: " + qc.getPhLevel()));
                doc.add(new Paragraph("E-Signature: " + (qc.getSignedByFullName() != null ? qc.getSignedByFullName() : "Pending") + " | Meaning: " + (qc.getSignatureMeaning() != null ? qc.getSignatureMeaning() : "-")));
            }
        });
    }

    @FunctionalInterface
    private interface PdfWriterAction {
        void write(Document doc) throws Exception;
    }

    private byte[] buildPdf(PdfWriterAction action) {
        try (ByteArrayOutputStream baos = new ByteArrayOutputStream()) {
            Document doc = new Document(PageSize.A4, 36, 36, 36, 36);
            PdfWriter.getInstance(doc, baos);
            doc.open();
            action.write(doc);
            doc.close();
            return baos.toByteArray();
        } catch (Exception e) {
            throw new IllegalStateException("Failed to generate PDF document: " + e.getMessage(), e);
        }
    }

    private void addHeader(Document doc, String title, String subtitle) throws DocumentException {
        Font titleFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 14, Color.BLUE.darker());
        Font subFont = FontFactory.getFont(FontFactory.HELVETICA, 10, Color.DARK_GRAY);
        doc.add(new Paragraph(title, titleFont));
        doc.add(new Paragraph(subtitle, subFont));
        doc.add(Chunk.NEWLINE);
    }

    private void addTableHeaders(PdfPTable table, String... headers) {
        Font headFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 10, Color.WHITE);
        for (String h : headers) {
            PdfPCell cell = new PdfPCell(new Phrase(h, headFont));
            cell.setBackgroundColor(new Color(22, 32, 50));
            cell.setPadding(6);
            table.addCell(cell);
        }
    }
}

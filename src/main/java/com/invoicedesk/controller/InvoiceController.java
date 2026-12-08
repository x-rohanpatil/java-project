package com.invoicedesk.controller;

import com.invoicedesk.dto.EmailInvoiceRequest;
import com.invoicedesk.dto.EmailSendResponse;
import com.invoicedesk.dto.InvoiceRequest;
import com.invoicedesk.dto.InvoiceResponse;
import com.invoicedesk.dto.MarkPaidRequest;
import com.invoicedesk.dto.ReminderSettingsRequest;
import com.invoicedesk.entity.Invoice;
import com.invoicedesk.entity.InvoiceStatus;
import com.invoicedesk.security.SecurityUtils;
import com.invoicedesk.service.EmailService;
import com.invoicedesk.service.InvoiceService;
import com.invoicedesk.service.PdfService;
import jakarta.validation.Valid;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/invoices")
public class InvoiceController {

    private final InvoiceService invoiceService;
    private final PdfService pdfService;
    private final EmailService emailService;

    public InvoiceController(
            InvoiceService invoiceService,
            PdfService pdfService,
            EmailService emailService) {
        this.invoiceService = invoiceService;
        this.pdfService = pdfService;
        this.emailService = emailService;
    }

    @GetMapping
    public ResponseEntity<List<InvoiceResponse>> listInvoices(
            @RequestParam(required = false) Long clientId,
            @RequestParam(required = false) InvoiceStatus status,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fromDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate toDate,
            @RequestParam(required = false) String search) {
        return ResponseEntity.ok(invoiceService.listInvoices(
                SecurityUtils.getCurrentUserId(), clientId, status, fromDate, toDate, search));
    }

    @GetMapping("/{id}")
    public ResponseEntity<InvoiceResponse> getInvoice(@PathVariable Long id) {
        return ResponseEntity.ok(invoiceService.getInvoice(SecurityUtils.getCurrentUserId(), id));
    }

    @PostMapping
    public ResponseEntity<InvoiceResponse> createInvoice(@Valid @RequestBody InvoiceRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(invoiceService.createInvoice(SecurityUtils.getCurrentUserId(), request));
    }

    @PutMapping("/{id}")
    public ResponseEntity<InvoiceResponse> updateInvoice(
            @PathVariable Long id,
            @Valid @RequestBody InvoiceRequest request) {
        return ResponseEntity.ok(invoiceService.updateInvoice(SecurityUtils.getCurrentUserId(), id, request));
    }

    @PostMapping("/{id}/issue")
    public ResponseEntity<InvoiceResponse> issueInvoice(@PathVariable Long id) {
        return ResponseEntity.ok(invoiceService.issueInvoice(SecurityUtils.getCurrentUserId(), id));
    }

    @PostMapping("/{id}/pay")
    public ResponseEntity<InvoiceResponse> markAsPaid(
            @PathVariable Long id,
            @Valid @RequestBody MarkPaidRequest request) {
        return ResponseEntity.ok(invoiceService.markAsPaid(SecurityUtils.getCurrentUserId(), id, request));
    }

    @PatchMapping("/{id}/reminders")
    public ResponseEntity<InvoiceResponse> updateReminderSettings(
            @PathVariable Long id,
            @Valid @RequestBody ReminderSettingsRequest request) {
        return ResponseEntity.ok(
                invoiceService.updateReminderSettings(SecurityUtils.getCurrentUserId(), id, request));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteInvoice(@PathVariable Long id) {
        invoiceService.deleteInvoice(SecurityUtils.getCurrentUserId(), id);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/{id}/pdf")
    public ResponseEntity<byte[]> downloadPdf(@PathVariable Long id) {
        PdfService.PdfDocumentResult result = pdfService.generateInvoicePdfForUser(
                SecurityUtils.getCurrentUserId(), id);
        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_PDF)
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        "attachment; filename=\"" + result.invoiceNumber() + ".pdf\"")
                .body(result.bytes());
    }

    @PostMapping("/{id}/email")
    public ResponseEntity<EmailSendResponse> emailInvoicePdf(
            @PathVariable Long id,
            @Valid @RequestBody(required = false) EmailInvoiceRequest request) {
        String customMessage = request != null ? request.getMessage() : null;
        return ResponseEntity.ok(
                emailService.sendInvoiceWithPdf(SecurityUtils.getCurrentUserId(), id, customMessage));
    }
}

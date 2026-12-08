package com.invoicedesk.service;

import com.invoicedesk.dto.*;
import com.invoicedesk.entity.*;
import com.invoicedesk.exception.BadRequestException;
import com.invoicedesk.exception.ResourceNotFoundException;
import com.invoicedesk.repository.InvoiceRepository;
import com.invoicedesk.repository.ReminderLogRepository;
import com.invoicedesk.util.GstCalculatorUtil;
import com.invoicedesk.util.IndianAmountInWordsUtil;
import com.invoicedesk.util.InvoiceNumberUtil;
import com.invoicedesk.util.ReminderTemplateUtil;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * Core business service for invoice lifecycle, GST calculations, numbering, and status transitions.
 */
@Service
public class InvoiceService {

    private final InvoiceRepository invoiceRepository;
    private final ReminderLogRepository reminderLogRepository;
    private final ClientService clientService;
    private final ProfileService profileService;

    public InvoiceService(
            InvoiceRepository invoiceRepository,
            ReminderLogRepository reminderLogRepository,
            ClientService clientService,
            ProfileService profileService) {
        this.invoiceRepository = invoiceRepository;
        this.reminderLogRepository = reminderLogRepository;
        this.clientService = clientService;
        this.profileService = profileService;
    }

    @Transactional
    public List<InvoiceResponse> listInvoices(
            Long userId,
            Long clientId,
            InvoiceStatus status,
            LocalDate fromDate,
            LocalDate toDate,
            String search) {
        refreshOverdueForUser(userId, LocalDate.now());
        String cleanSearch = (search == null || search.isBlank()) ? null : search.trim();
        return invoiceRepository.searchInvoices(userId, clientId, status, fromDate, toDate, cleanSearch)
                .stream()
                .map(inv -> toResponse(inv, false))
                .toList();
    }

    @Transactional
    public InvoiceResponse getInvoice(Long userId, Long invoiceId) {
        refreshOverdueForUser(userId, LocalDate.now());
        Invoice invoice = getInvoiceEntity(userId, invoiceId);
        return toResponse(invoice, true);
    }

    @Transactional(readOnly = true)
    public Invoice getInvoiceEntity(Long userId, Long invoiceId) {
        return invoiceRepository.findByIdAndUserId(invoiceId, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Invoice not found"));
    }

    @Transactional
    public InvoiceResponse createInvoice(Long userId, InvoiceRequest request) {
        validateDates(request.getIssueDate(), request.getDueDate());
        User user = profileService.getUserEntity(userId);
        Client client = clientService.getClientEntity(userId, request.getClientId());

        int year = request.getIssueDate().getYear();
        String prefix = InvoiceNumberUtil.prefixForYear(year);
        String lastNumber = invoiceRepository
                .findTopByUserIdAndInvoiceNumberStartingWithOrderByInvoiceNumberDesc(userId, prefix)
                .map(Invoice::getInvoiceNumber)
                .orElse(null);

        Invoice invoice = new Invoice();
        invoice.setUser(user);
        invoice.setClient(client);
        invoice.setInvoiceNumber(InvoiceNumberUtil.nextInvoiceNumber(year, lastNumber));
        populateInvoiceDetails(invoice, user, client, request, LocalDate.now());

        Invoice saved = invoiceRepository.save(invoice);
        return toResponse(saved, true);
    }

    @Transactional
    public InvoiceResponse updateInvoice(Long userId, Long invoiceId, InvoiceRequest request) {
        Invoice invoice = getInvoiceEntity(userId, invoiceId);
        if (invoice.getStatus() != InvoiceStatus.DRAFT) {
            throw new BadRequestException("Only DRAFT invoices can be edited");
        }
        validateDates(request.getIssueDate(), request.getDueDate());

        User user = invoice.getUser();
        Client client = clientService.getClientEntity(userId, request.getClientId());
        invoice.setClient(client);
        populateInvoiceDetails(invoice, user, client, request, LocalDate.now());

        Invoice saved = invoiceRepository.save(invoice);
        return toResponse(saved, true);
    }

    @Transactional
    public InvoiceResponse issueInvoice(Long userId, Long invoiceId) {
        Invoice invoice = getInvoiceEntity(userId, invoiceId);
        if (invoice.getStatus() != InvoiceStatus.DRAFT) {
            throw new BadRequestException("Only DRAFT invoices can be issued");
        }
        invoice.setStatus(resolveActiveStatus(false, invoice.getDueDate(), LocalDate.now()));
        return toResponse(invoiceRepository.save(invoice), true);
    }

    @Transactional
    public InvoiceResponse markAsPaid(Long userId, Long invoiceId, MarkPaidRequest request) {
        Invoice invoice = getInvoiceEntity(userId, invoiceId);
        if (invoice.getStatus() == InvoiceStatus.PAID) {
            throw new BadRequestException("Invoice is already marked as paid");
        }
        if (invoice.getStatus() == InvoiceStatus.DRAFT) {
            throw new BadRequestException("Issue the draft invoice before marking it as paid");
        }
        invoice.setStatus(InvoiceStatus.PAID);
        invoice.setPaymentDate(request.getPaymentDate());
        invoice.setPaymentMode(request.getPaymentMode());
        return toResponse(invoiceRepository.save(invoice), true);
    }

    @Transactional
    public InvoiceResponse updateReminderSettings(
            Long userId, Long invoiceId, ReminderSettingsRequest request) {
        Invoice invoice = getInvoiceEntity(userId, invoiceId);
        if (invoice.getStatus() == InvoiceStatus.PAID) {
            throw new BadRequestException("Cannot modify reminder settings for a paid invoice");
        }
        invoice.setRemindersEnabled(request.isRemindersEnabled());
        if (request.getReminderTemplate() != null && !request.getReminderTemplate().isBlank()) {
            invoice.setReminderTemplate(request.getReminderTemplate());
        } else {
            invoice.setReminderTemplate(invoice.getUser().getDefaultReminderTemplate() != null
                    ? invoice.getUser().getDefaultReminderTemplate()
                    : ReminderTemplateUtil.DEFAULT_TEMPLATE);
        }
        return toResponse(invoiceRepository.save(invoice), true);
    }

    @Transactional
    public void deleteInvoice(Long userId, Long invoiceId) {
        Invoice invoice = getInvoiceEntity(userId, invoiceId);
        if (invoice.getStatus() == InvoiceStatus.PAID) {
            throw new BadRequestException("Paid invoices are locked and cannot be deleted");
        }
        List<ReminderLog> logs = reminderLogRepository.findByInvoiceIdOrderBySentAtDesc(invoice.getId());
        if (!logs.isEmpty()) {
            reminderLogRepository.deleteAll(logs);
        }
        invoiceRepository.delete(invoice);
    }

    /**
     * Marks any PENDING invoices whose dueDate is strictly before today as OVERDUE.
     */
    @Transactional
    public int refreshAllOverdueStatuses(LocalDate today) {
        List<Invoice> overdue = invoiceRepository.findByStatusAndDueDateBefore(InvoiceStatus.PENDING, today);
        for (Invoice invoice : overdue) {
            invoice.setStatus(InvoiceStatus.OVERDUE);
        }
        if (!overdue.isEmpty()) {
            invoiceRepository.saveAll(overdue);
        }
        return overdue.size();
    }

    @Transactional
    public void refreshOverdueForUser(Long userId, LocalDate today) {
        List<Invoice> overdue = invoiceRepository
                .findByUserIdAndStatusAndDueDateBefore(userId, InvoiceStatus.PENDING, today);
        if (!overdue.isEmpty()) {
            for (Invoice invoice : overdue) {
                invoice.setStatus(InvoiceStatus.OVERDUE);
            }
            invoiceRepository.saveAll(overdue);
        }
    }

    public static InvoiceStatus resolveActiveStatus(boolean saveAsDraft, LocalDate dueDate, LocalDate today) {
        if (saveAsDraft) {
            return InvoiceStatus.DRAFT;
        }
        return dueDate.isBefore(today) ? InvoiceStatus.OVERDUE : InvoiceStatus.PENDING;
    }

    private void populateInvoiceDetails(
            Invoice invoice, User user, Client client, InvoiceRequest request, LocalDate today) {
        invoice.setIssueDate(request.getIssueDate());
        invoice.setDueDate(request.getDueDate());
        invoice.setNotes(request.getNotes() != null && !request.getNotes().isBlank()
                ? request.getNotes().trim() : null);
        invoice.setRemindersEnabled(request.isRemindersEnabled());

        String template = request.getReminderTemplate();
        if (template == null || template.isBlank()) {
            template = user.getDefaultReminderTemplate() != null
                    ? user.getDefaultReminderTemplate()
                    : ReminderTemplateUtil.DEFAULT_TEMPLATE;
        }
        invoice.setReminderTemplate(template);

        invoice.clearItems();
        List<BigDecimal> lineAmounts = new ArrayList<>();
        for (InvoiceItemRequest itemReq : request.getItems()) {
            BigDecimal lineAmount = GstCalculatorUtil.calculateLineAmount(
                    itemReq.getQuantity(), itemReq.getRate());
            InvoiceItem item = new InvoiceItem();
            item.setDescription(itemReq.getDescription().trim());
            item.setQuantity(itemReq.getQuantity());
            item.setRate(itemReq.getRate());
            item.setAmount(lineAmount);
            invoice.addItem(item);
            lineAmounts.add(lineAmount);
        }

        GstCalculatorUtil.GstBreakdown gst = GstCalculatorUtil.calculate(
                lineAmounts, request.getGstRate(), user.getState(), client.getState());
        invoice.setGstRate(gst.gstRate());
        invoice.setIntraState(gst.intraState());
        invoice.setSubtotal(gst.subtotal());
        invoice.setCgstAmount(gst.cgstAmount());
        invoice.setSgstAmount(gst.sgstAmount());
        invoice.setIgstAmount(gst.igstAmount());
        invoice.setTotalTax(gst.totalTax());
        invoice.setGrandTotal(gst.grandTotal());
        invoice.setStatus(resolveActiveStatus(request.isSaveAsDraft(), request.getDueDate(), today));
    }

    private void validateDates(LocalDate issueDate, LocalDate dueDate) {
        if (dueDate.isBefore(issueDate)) {
            throw new BadRequestException("Due date cannot be before issue date");
        }
    }

    public InvoiceResponse toResponse(Invoice invoice, boolean includeLogs) {
        InvoiceResponse dto = new InvoiceResponse();
        dto.setId(invoice.getId());
        dto.setInvoiceNumber(invoice.getInvoiceNumber());
        dto.setClient(clientService.toResponse(invoice.getClient()));
        dto.setIssueDate(invoice.getIssueDate());
        dto.setDueDate(invoice.getDueDate());
        dto.setGstRate(invoice.getGstRate());
        dto.setIntraState(invoice.isIntraState());
        dto.setSubtotal(invoice.getSubtotal());
        dto.setCgstAmount(invoice.getCgstAmount());
        dto.setSgstAmount(invoice.getSgstAmount());
        dto.setIgstAmount(invoice.getIgstAmount());
        dto.setTotalTax(invoice.getTotalTax());
        dto.setGrandTotal(invoice.getGrandTotal());
        dto.setAmountInWords(IndianAmountInWordsUtil.convert(invoice.getGrandTotal()));
        dto.setStatus(invoice.getStatus());
        dto.setNotes(invoice.getNotes());
        dto.setPaymentDate(invoice.getPaymentDate());
        dto.setPaymentMode(invoice.getPaymentMode());
        dto.setRemindersEnabled(invoice.isRemindersEnabled());
        dto.setReminderTemplate(invoice.getReminderTemplate());
        dto.setCreatedAt(invoice.getCreatedAt());
        dto.setUpdatedAt(invoice.getUpdatedAt());

        List<InvoiceItemResponse> itemDtos = invoice.getItems().stream().map(item -> {
            InvoiceItemResponse itemDto = new InvoiceItemResponse();
            itemDto.setId(item.getId());
            itemDto.setDescription(item.getDescription());
            itemDto.setQuantity(item.getQuantity());
            itemDto.setRate(item.getRate());
            itemDto.setAmount(item.getAmount());
            return itemDto;
        }).toList();
        dto.setItems(itemDtos);

        if (includeLogs) {
            List<ReminderLogResponse> logs = reminderLogRepository
                    .findByInvoiceIdOrderBySentAtDesc(invoice.getId())
                    .stream()
                    .map(log -> {
                        ReminderLogResponse logDto = new ReminderLogResponse();
                        logDto.setId(log.getId());
                        logDto.setReminderType(log.getReminderType());
                        logDto.setStatus(log.getStatus());
                        logDto.setRecipientEmail(log.getRecipientEmail());
                        logDto.setSubject(log.getSubject());
                        logDto.setErrorMessage(log.getErrorMessage());
                        logDto.setSentAt(log.getSentAt());
                        return logDto;
                    }).toList();
            dto.setReminderLogs(logs);
        }
        return dto;
    }
}

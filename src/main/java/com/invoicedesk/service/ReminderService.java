package com.invoicedesk.service;

import com.invoicedesk.dto.ReminderLogResponse;
import com.invoicedesk.entity.*;
import com.invoicedesk.repository.InvoiceRepository;
import com.invoicedesk.repository.ReminderLogRepository;
import com.invoicedesk.util.ReminderTemplateUtil;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Optional;

/**
 * Evaluates due-date milestones and sends automated reminder emails while preventing duplicates.
 */
@Service
public class ReminderService {

    private static final Logger log = LoggerFactory.getLogger(ReminderService.class);

    private final InvoiceRepository invoiceRepository;
    private final ReminderLogRepository reminderLogRepository;
    private final InvoiceService invoiceService;
    private final EmailService emailService;

    public ReminderService(
            InvoiceRepository invoiceRepository,
            ReminderLogRepository reminderLogRepository,
            InvoiceService invoiceService,
            EmailService emailService) {
        this.invoiceRepository = invoiceRepository;
        this.reminderLogRepository = reminderLogRepository;
        this.invoiceService = invoiceService;
        this.emailService = emailService;
    }

    public record ReminderRunSummary(
            int overdueMarked,
            int remindersAttempted,
            int sentCount,
            int failedCount
    ) {
    }

    /**
     * Determines which reminder milestone applies on a given date, if any.
     * -3 days: BEFORE_DUE
     *  0 days: ON_DUE
     * +3 days: OVERDUE_1
     * +6 days: OVERDUE_2
     * +9 days: OVERDUE_3 (maximum 3 overdue reminders)
     */
    public static Optional<ReminderType> determineReminderType(LocalDate dueDate, LocalDate today) {
        if (dueDate == null || today == null) {
            return Optional.empty();
        }
        long daysFromDue = ChronoUnit.DAYS.between(dueDate, today);
        if (daysFromDue == -3) {
            return Optional.of(ReminderType.BEFORE_DUE);
        }
        if (daysFromDue == 0) {
            return Optional.of(ReminderType.ON_DUE);
        }
        if (daysFromDue == 3) {
            return Optional.of(ReminderType.OVERDUE_1);
        }
        if (daysFromDue == 6) {
            return Optional.of(ReminderType.OVERDUE_2);
        }
        if (daysFromDue == 9) {
            return Optional.of(ReminderType.OVERDUE_3);
        }
        return Optional.empty();
    }

    @Transactional
    public ReminderRunSummary processDailyReminders(LocalDate today) {
        int overdueMarked = invoiceService.refreshAllOverdueStatuses(today);
        List<Invoice> candidates = invoiceRepository.findByRemindersEnabledTrueAndStatusIn(
                List.of(InvoiceStatus.PENDING, InvoiceStatus.OVERDUE));

        int attempted = 0;
        int sent = 0;
        int failed = 0;

        for (Invoice invoice : candidates) {
            Optional<ReminderType> maybeType = determineReminderType(invoice.getDueDate(), today);
            if (maybeType.isEmpty()) {
                continue;
            }
            ReminderType type = maybeType.get();
            if (reminderLogRepository.existsByInvoiceIdAndReminderType(invoice.getId(), type)) {
                continue;
            }

            attempted++;
            ReminderLog logEntry = dispatchAndLog(invoice, type);
            if (logEntry.getStatus() == ReminderStatus.SENT) {
                sent++;
            } else {
                failed++;
            }
        }

        log.info("Reminder run for {}: overdueMarked={}, attempted={}, sent={}, failed={}",
                today, overdueMarked, attempted, sent, failed);
        return new ReminderRunSummary(overdueMarked, attempted, sent, failed);
    }

    @Transactional(readOnly = true)
    public List<ReminderLogResponse> getReminderLogsForInvoice(Long userId, Long invoiceId) {
        Invoice invoice = invoiceService.getInvoiceEntity(userId, invoiceId);
        return reminderLogRepository.findByInvoiceIdOrderBySentAtDesc(invoice.getId())
                .stream()
                .map(entry -> {
                    ReminderLogResponse dto = new ReminderLogResponse();
                    dto.setId(entry.getId());
                    dto.setReminderType(entry.getReminderType());
                    dto.setStatus(entry.getStatus());
                    dto.setRecipientEmail(entry.getRecipientEmail());
                    dto.setSubject(entry.getSubject());
                    dto.setErrorMessage(entry.getErrorMessage());
                    dto.setSentAt(entry.getSentAt());
                    return dto;
                })
                .toList();
    }

    private ReminderLog dispatchAndLog(Invoice invoice, ReminderType type) {
        String recipient = invoice.getClient().getEmail();
        String subject = buildSubject(invoice, type);
        String body = ReminderTemplateUtil.render(invoice.getReminderTemplate(), invoice);

        String error = emailService.sendReminderEmail(recipient, subject, body);

        ReminderLog entry = new ReminderLog();
        entry.setInvoice(invoice);
        entry.setReminderType(type);
        entry.setRecipientEmail(recipient);
        entry.setSubject(subject);
        entry.setSentAt(LocalDateTime.now());
        if (error == null) {
            entry.setStatus(ReminderStatus.SENT);
        } else {
            entry.setStatus(ReminderStatus.FAILED);
            entry.setErrorMessage(error.length() > 490 ? error.substring(0, 490) : error);
        }
        return reminderLogRepository.save(entry);
    }

    private String buildSubject(Invoice invoice, ReminderType type) {
        String prefix = switch (type) {
            case BEFORE_DUE -> "Upcoming Due Date: ";
            case ON_DUE -> "Payment Due Today: ";
            case OVERDUE_1, OVERDUE_2, OVERDUE_3 -> "Overdue Payment Reminder: ";
        };
        return prefix + "Invoice " + invoice.getInvoiceNumber()
                + " (" + invoice.getUser().getBusinessName() + ")";
    }
}

package com.invoicedesk.service;

import com.invoicedesk.entity.*;
import com.invoicedesk.repository.InvoiceRepository;
import com.invoicedesk.repository.ReminderLogRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ReminderServiceTest {

    @Mock
    private InvoiceRepository invoiceRepository;

    @Mock
    private ReminderLogRepository reminderLogRepository;

    @Mock
    private InvoiceService invoiceService;

    @Mock
    private EmailService emailService;

    @InjectMocks
    private ReminderService reminderService;

    private Invoice invoice;

    @BeforeEach
    void setUp() {
        User user = new User();
        user.setId(1L);
        user.setBusinessName("Aarav Consulting");

        Client client = new Client();
        client.setId(2L);
        client.setName("Zenith Labs");
        client.setEmail("accounts@zenithlabs.in");

        invoice = new Invoice();
        invoice.setId(50L);
        invoice.setUser(user);
        invoice.setClient(client);
        invoice.setInvoiceNumber("INV-2026-0008");
        invoice.setIssueDate(LocalDate.of(2026, 12, 1));
        invoice.setDueDate(LocalDate.of(2026, 12, 10));
        invoice.setGrandTotal(new BigDecimal("11800.00"));
        invoice.setStatus(InvoiceStatus.PENDING);
        invoice.setRemindersEnabled(true);
    }

    @Test
    void determinesAllFiveReminderMilestonesAndStopsAfterThreeOverdue() {
        LocalDate dueDate = LocalDate.of(2026, 12, 10);

        assertEquals(Optional.of(ReminderType.BEFORE_DUE),
                ReminderService.determineReminderType(dueDate, LocalDate.of(2026, 12, 7)));
        assertEquals(Optional.of(ReminderType.ON_DUE),
                ReminderService.determineReminderType(dueDate, LocalDate.of(2026, 12, 10)));
        assertEquals(Optional.of(ReminderType.OVERDUE_1),
                ReminderService.determineReminderType(dueDate, LocalDate.of(2026, 12, 13)));
        assertEquals(Optional.of(ReminderType.OVERDUE_2),
                ReminderService.determineReminderType(dueDate, LocalDate.of(2026, 12, 16)));
        assertEquals(Optional.of(ReminderType.OVERDUE_3),
                ReminderService.determineReminderType(dueDate, LocalDate.of(2026, 12, 19)));

        // Non-milestone days and >9 days overdue (4th overdue) must not trigger
        assertEquals(Optional.empty(),
                ReminderService.determineReminderType(dueDate, LocalDate.of(2026, 12, 8)));
        assertEquals(Optional.empty(),
                ReminderService.determineReminderType(dueDate, LocalDate.of(2026, 12, 22)));
    }

    @Test
    void skipsReminderIfAlreadyLogged() {
        LocalDate today = LocalDate.of(2026, 12, 7); // 3 days before due
        when(invoiceService.refreshAllOverdueStatuses(today)).thenReturn(0);
        when(invoiceRepository.findByRemindersEnabledTrueAndStatusIn(anyList())).thenReturn(List.of(invoice));
        when(reminderLogRepository.existsByInvoiceIdAndReminderType(50L, ReminderType.BEFORE_DUE))
                .thenReturn(true);

        ReminderService.ReminderRunSummary summary = reminderService.processDailyReminders(today);

        assertEquals(0, summary.remindersAttempted());
        verify(emailService, never()).sendReminderEmail(anyString(), anyString(), anyString());
        verify(reminderLogRepository, never()).save(any());
    }

    @Test
    void logsFailedReminderWithoutCrashingWhenSmtpFails() {
        LocalDate today = LocalDate.of(2026, 12, 13); // 3 days overdue -> OVERDUE_1
        invoice.setStatus(InvoiceStatus.OVERDUE);

        when(invoiceService.refreshAllOverdueStatuses(today)).thenReturn(0);
        when(invoiceRepository.findByRemindersEnabledTrueAndStatusIn(anyList())).thenReturn(List.of(invoice));
        when(reminderLogRepository.existsByInvoiceIdAndReminderType(50L, ReminderType.OVERDUE_1))
                .thenReturn(false);
        when(emailService.sendReminderEmail(eq("accounts@zenithlabs.in"), anyString(), anyString()))
                .thenReturn("Connection refused: SMTP server offline");
        when(reminderLogRepository.save(any(ReminderLog.class))).thenAnswer(inv -> inv.getArgument(0));

        ReminderService.ReminderRunSummary summary = reminderService.processDailyReminders(today);

        assertEquals(1, summary.remindersAttempted());
        assertEquals(0, summary.sentCount());
        assertEquals(1, summary.failedCount());

        ArgumentCaptor<ReminderLog> captor = ArgumentCaptor.forClass(ReminderLog.class);
        verify(reminderLogRepository).save(captor.capture());
        assertEquals(ReminderStatus.FAILED, captor.getValue().getStatus());
        assertEquals(ReminderType.OVERDUE_1, captor.getValue().getReminderType());
        assertTrue(captor.getValue().getErrorMessage().contains("SMTP server offline"));
    }
}

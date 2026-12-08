package com.invoicedesk.service;

import com.invoicedesk.dto.InvoiceItemRequest;
import com.invoicedesk.dto.InvoiceRequest;
import com.invoicedesk.dto.MarkPaidRequest;
import com.invoicedesk.entity.*;
import com.invoicedesk.exception.BadRequestException;
import com.invoicedesk.repository.InvoiceRepository;
import com.invoicedesk.repository.ReminderLogRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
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
class InvoiceServiceTest {

    @Mock
    private InvoiceRepository invoiceRepository;

    @Mock
    private ReminderLogRepository reminderLogRepository;

    @Mock
    private ClientService clientService;

    @Mock
    private ProfileService profileService;

    @InjectMocks
    private InvoiceService invoiceService;

    private User freelancer;
    private Client intraStateClient;

    @BeforeEach
    void setUp() {
        freelancer = new User();
        freelancer.setId(1L);
        freelancer.setBusinessName("Aarav Tech Consulting");
        freelancer.setState("Maharashtra");

        intraStateClient = new Client();
        intraStateClient.setId(5L);
        intraStateClient.setName("Kiran Retail");
        intraStateClient.setEmail("billing@kiranretail.in");
        intraStateClient.setState("Maharashtra");
    }

    @Test
    void createsInvoiceWithAutoNumberAndIntraStateGst() {
        Invoice existing = new Invoice();
        existing.setInvoiceNumber("INV-2026-0004");

        when(profileService.getUserEntity(1L)).thenReturn(freelancer);
        when(clientService.getClientEntity(1L, 5L)).thenReturn(intraStateClient);
        when(clientService.toResponse(intraStateClient)).thenReturn(new com.invoicedesk.dto.ClientResponse());
        when(invoiceRepository.findTopByUserIdAndInvoiceNumberStartingWithOrderByInvoiceNumberDesc(1L, "INV-2026-"))
                .thenReturn(Optional.of(existing));
        when(invoiceRepository.save(any(Invoice.class))).thenAnswer(inv -> {
            Invoice saved = inv.getArgument(0);
            saved.setId(99L);
            return saved;
        });
        when(reminderLogRepository.findByInvoiceIdOrderBySentAtDesc(99L)).thenReturn(List.of());

        InvoiceItemRequest item = new InvoiceItemRequest();
        item.setDescription("Spring Boot API Development");
        item.setQuantity(new BigDecimal("10"));
        item.setRate(new BigDecimal("1500.00"));

        InvoiceRequest req = new InvoiceRequest();
        req.setClientId(5L);
        req.setIssueDate(LocalDate.of(2026, 12, 1));
        req.setDueDate(LocalDate.of(2026, 12, 15));
        req.setGstRate(new BigDecimal("18"));
        req.setSaveAsDraft(false);
        req.setItems(List.of(item));

        var response = invoiceService.createInvoice(1L, req);

        assertEquals("INV-2026-0005", response.getInvoiceNumber());
        assertEquals(new BigDecimal("15000.00"), response.getSubtotal());
        assertEquals(new BigDecimal("1350.00"), response.getCgstAmount());
        assertEquals(new BigDecimal("1350.00"), response.getSgstAmount());
        assertEquals(new BigDecimal("17700.00"), response.getGrandTotal());
        assertEquals(InvoiceStatus.PENDING, response.getStatus());
    }

    @Test
    void resolvesOverdueStatusWhenDueDatePassedForActiveInvoice() {
        LocalDate today = LocalDate.of(2026, 12, 6);
        assertEquals(InvoiceStatus.DRAFT, InvoiceService.resolveActiveStatus(true, today.minusDays(5), today));
        assertEquals(InvoiceStatus.OVERDUE, InvoiceService.resolveActiveStatus(false, today.minusDays(1), today));
        assertEquals(InvoiceStatus.PENDING, InvoiceService.resolveActiveStatus(false, today, today));
    }

    @Test
    void blocksEditingNonDraftInvoice() {
        Invoice pendingInvoice = new Invoice();
        pendingInvoice.setId(20L);
        pendingInvoice.setStatus(InvoiceStatus.PENDING);

        when(invoiceRepository.findByIdAndUserId(20L, 1L)).thenReturn(Optional.of(pendingInvoice));

        InvoiceRequest req = new InvoiceRequest();
        req.setClientId(5L);
        req.setIssueDate(LocalDate.now());
        req.setDueDate(LocalDate.now().plusDays(7));
        req.setItems(List.of(new InvoiceItemRequest()));

        assertThrows(BadRequestException.class, () -> invoiceService.updateInvoice(1L, 20L, req));
        verify(invoiceRepository, never()).save(any());
    }

    @Test
    void marksPendingInvoiceAsPaidAndPreventsDuplicatePayment() {
        Invoice invoice = new Invoice();
        invoice.setId(30L);
        invoice.setUser(freelancer);
        invoice.setClient(intraStateClient);
        invoice.setStatus(InvoiceStatus.OVERDUE);
        invoice.setGrandTotal(new BigDecimal("11800.00"));

        when(invoiceRepository.findByIdAndUserId(30L, 1L)).thenReturn(Optional.of(invoice));
        when(invoiceRepository.save(any(Invoice.class))).thenAnswer(inv -> inv.getArgument(0));
        when(clientService.toResponse(intraStateClient)).thenReturn(new com.invoicedesk.dto.ClientResponse());
        when(reminderLogRepository.findByInvoiceIdOrderBySentAtDesc(30L)).thenReturn(List.of());

        MarkPaidRequest payReq = new MarkPaidRequest();
        payReq.setPaymentDate(LocalDate.of(2026, 12, 6));
        payReq.setPaymentMode(PaymentMode.UPI);

        var paid = invoiceService.markAsPaid(1L, 30L, payReq);
        assertEquals(InvoiceStatus.PAID, paid.getStatus());
        assertEquals(PaymentMode.UPI, paid.getPaymentMode());

        // Second payment attempt must fail because paid invoices are locked
        assertThrows(BadRequestException.class, () -> invoiceService.markAsPaid(1L, 30L, payReq));
    }

    @Test
    void refreshAllOverdueStatusesUpdatesExpiredPendingInvoices() {
        Invoice expired = new Invoice();
        expired.setId(40L);
        expired.setStatus(InvoiceStatus.PENDING);
        expired.setDueDate(LocalDate.of(2026, 12, 1));

        LocalDate today = LocalDate.of(2026, 12, 6);
        when(invoiceRepository.findByStatusAndDueDateBefore(InvoiceStatus.PENDING, today))
                .thenReturn(List.of(expired));

        int updated = invoiceService.refreshAllOverdueStatuses(today);

        assertEquals(1, updated);
        assertEquals(InvoiceStatus.OVERDUE, expired.getStatus());
        verify(invoiceRepository).saveAll(List.of(expired));
    }
}

package com.invoicedesk.service;

import com.invoicedesk.dto.DashboardResponse;
import com.invoicedesk.dto.DashboardResponse.MonthlyIncomeDto;
import com.invoicedesk.dto.DashboardResponse.OverdueClientDto;
import com.invoicedesk.entity.Client;
import com.invoicedesk.entity.Invoice;
import com.invoicedesk.entity.InvoiceStatus;
import com.invoicedesk.repository.InvoiceRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.*;

/**
 * Computes dashboard metrics: monthly earnings, pending/overdue totals,
 * 6-month revenue chart data, and top overdue clients.
 */
@Service
public class DashboardService {

    private static final DateTimeFormatter MONTH_LABEL_FORMAT = DateTimeFormatter.ofPattern("MMM yyyy");

    private final InvoiceRepository invoiceRepository;
    private final InvoiceService invoiceService;

    public DashboardService(InvoiceRepository invoiceRepository, InvoiceService invoiceService) {
        this.invoiceRepository = invoiceRepository;
        this.invoiceService = invoiceService;
    }

    @Transactional
    public DashboardResponse getSummary(Long userId) {
        LocalDate today = LocalDate.now();
        invoiceService.refreshOverdueForUser(userId, today);

        List<Invoice> invoices = invoiceRepository.findByUserIdOrderByIssueDateDescIdDesc(userId);
        YearMonth currentMonth = YearMonth.from(today);

        BigDecimal thisMonthEarnings = BigDecimal.ZERO;
        BigDecimal totalPending = BigDecimal.ZERO;
        BigDecimal totalOverdue = BigDecimal.ZERO;

        Map<String, Long> statusCounts = new LinkedHashMap<>();
        for (InvoiceStatus status : InvoiceStatus.values()) {
            statusCounts.put(status.name(), 0L);
        }

        // Prepare last 6 months buckets in chronological order
        Map<YearMonth, BigDecimal> monthlyBuckets = new LinkedHashMap<>();
        for (int i = 5; i >= 0; i--) {
            monthlyBuckets.put(currentMonth.minusMonths(i), BigDecimal.ZERO);
        }

        Map<Long, OverdueClientDto> overdueByClient = new HashMap<>();

        for (Invoice invoice : invoices) {
            InvoiceStatus status = invoice.getStatus();
            statusCounts.merge(status.name(), 1L, Long::sum);

            if (status == InvoiceStatus.PAID) {
                LocalDate effectiveDate = invoice.getPaymentDate() != null
                        ? invoice.getPaymentDate() : invoice.getIssueDate();
                YearMonth paidMonth = YearMonth.from(effectiveDate);
                if (paidMonth.equals(currentMonth)) {
                    thisMonthEarnings = thisMonthEarnings.add(invoice.getGrandTotal());
                }
                if (monthlyBuckets.containsKey(paidMonth)) {
                    monthlyBuckets.put(paidMonth, monthlyBuckets.get(paidMonth).add(invoice.getGrandTotal()));
                }
            } else if (status == InvoiceStatus.PENDING) {
                totalPending = totalPending.add(invoice.getGrandTotal());
            } else if (status == InvoiceStatus.OVERDUE) {
                totalOverdue = totalOverdue.add(invoice.getGrandTotal());
                Client client = invoice.getClient();
                long daysLate = Math.max(1, ChronoUnit.DAYS.between(invoice.getDueDate(), today));
                OverdueClientDto entry = overdueByClient.computeIfAbsent(client.getId(), id -> {
                    OverdueClientDto dto = new OverdueClientDto();
                    dto.setClientId(client.getId());
                    dto.setClientName(client.getName());
                    dto.setClientEmail(client.getEmail());
                    dto.setOverdueAmount(BigDecimal.ZERO);
                    dto.setOverdueInvoices(0);
                    dto.setMaxDaysLate(0);
                    return dto;
                });
                entry.setOverdueAmount(entry.getOverdueAmount().add(invoice.getGrandTotal()));
                entry.setOverdueInvoices(entry.getOverdueInvoices() + 1);
                entry.setMaxDaysLate(Math.max(entry.getMaxDaysLate(), daysLate));
            }
        }

        List<MonthlyIncomeDto> monthlyIncome = monthlyBuckets.entrySet().stream()
                .map(e -> new MonthlyIncomeDto(e.getKey().format(MONTH_LABEL_FORMAT), e.getValue()))
                .toList();

        List<OverdueClientDto> topOverdueClients = overdueByClient.values().stream()
                .sorted(Comparator.comparing(OverdueClientDto::getOverdueAmount).reversed())
                .limit(5)
                .toList();

        DashboardResponse response = new DashboardResponse();
        response.setThisMonthEarnings(thisMonthEarnings);
        response.setTotalPending(totalPending);
        response.setTotalOverdue(totalOverdue);
        response.setStatusCounts(statusCounts);
        response.setMonthlyIncome(monthlyIncome);
        response.setTopOverdueClients(topOverdueClients);
        return response;
    }
}

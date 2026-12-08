package com.invoicedesk.dto;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

public class DashboardResponse {

    private BigDecimal thisMonthEarnings;
    private BigDecimal totalPending;
    private BigDecimal totalOverdue;
    private Map<String, Long> statusCounts;
    private List<MonthlyIncomeDto> monthlyIncome;
    private List<OverdueClientDto> topOverdueClients;

    public static class MonthlyIncomeDto {
        private String monthLabel;
        private BigDecimal amount;

        public MonthlyIncomeDto(String monthLabel, BigDecimal amount) {
            this.monthLabel = monthLabel;
            this.amount = amount;
        }

        public String getMonthLabel() {
            return monthLabel;
        }

        public void setMonthLabel(String monthLabel) {
            this.monthLabel = monthLabel;
        }

        public BigDecimal getAmount() {
            return amount;
        }

        public void setAmount(BigDecimal amount) {
            this.amount = amount;
        }
    }

    public static class OverdueClientDto {
        private Long clientId;
        private String clientName;
        private String clientEmail;
        private BigDecimal overdueAmount;
        private long overdueInvoices;
        private long maxDaysLate;

        public Long getClientId() {
            return clientId;
        }

        public void setClientId(Long clientId) {
            this.clientId = clientId;
        }

        public String getClientName() {
            return clientName;
        }

        public void setClientName(String clientName) {
            this.clientName = clientName;
        }

        public String getClientEmail() {
            return clientEmail;
        }

        public void setClientEmail(String clientEmail) {
            this.clientEmail = clientEmail;
        }

        public BigDecimal getOverdueAmount() {
            return overdueAmount;
        }

        public void setOverdueAmount(BigDecimal overdueAmount) {
            this.overdueAmount = overdueAmount;
        }

        public long getOverdueInvoices() {
            return overdueInvoices;
        }

        public void setOverdueInvoices(long overdueInvoices) {
            this.overdueInvoices = overdueInvoices;
        }

        public long getMaxDaysLate() {
            return maxDaysLate;
        }

        public void setMaxDaysLate(long maxDaysLate) {
            this.maxDaysLate = maxDaysLate;
        }
    }

    public BigDecimal getThisMonthEarnings() {
        return thisMonthEarnings;
    }

    public void setThisMonthEarnings(BigDecimal thisMonthEarnings) {
        this.thisMonthEarnings = thisMonthEarnings;
    }

    public BigDecimal getTotalPending() {
        return totalPending;
    }

    public void setTotalPending(BigDecimal totalPending) {
        this.totalPending = totalPending;
    }

    public BigDecimal getTotalOverdue() {
        return totalOverdue;
    }

    public void setTotalOverdue(BigDecimal totalOverdue) {
        this.totalOverdue = totalOverdue;
    }

    public Map<String, Long> getStatusCounts() {
        return statusCounts;
    }

    public void setStatusCounts(Map<String, Long> statusCounts) {
        this.statusCounts = statusCounts;
    }

    public List<MonthlyIncomeDto> getMonthlyIncome() {
        return monthlyIncome;
    }

    public void setMonthlyIncome(List<MonthlyIncomeDto> monthlyIncome) {
        this.monthlyIncome = monthlyIncome;
    }

    public List<OverdueClientDto> getTopOverdueClients() {
        return topOverdueClients;
    }

    public void setTopOverdueClients(List<OverdueClientDto> topOverdueClients) {
        this.topOverdueClients = topOverdueClients;
    }
}

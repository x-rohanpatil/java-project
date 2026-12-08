package com.invoicedesk.entity;

/**
 * Lifecycle states of an invoice.
 * DRAFT invoices can be edited. PENDING invoices are sent/issued and awaiting payment.
 * OVERDUE is set automatically when dueDate passes and status is PENDING.
 * PAID invoices are locked from further edits.
 */
public enum InvoiceStatus {
    DRAFT,
    PENDING,
    PAID,
    OVERDUE
}

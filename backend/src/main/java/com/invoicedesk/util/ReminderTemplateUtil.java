package com.invoicedesk.util;

import com.invoicedesk.entity.Invoice;

import java.time.format.DateTimeFormatter;

/**
 * Provides the default email reminder template and substitutes invoice placeholders.
 */
public final class ReminderTemplateUtil {

    public static final String DEFAULT_TEMPLATE = """
            Dear {{clientName}},

            This is a friendly reminder regarding invoice {{invoiceNumber}} dated {{issueDate}} for Rs. {{grandTotal}}.
            The payment due date is {{dueDate}}.

            If you have already processed this payment, please disregard this note.
            Otherwise, you can settle the balance using the bank or UPI details mentioned on the invoice.

            Thank you,
            {{businessName}}""";

    private static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter.ofPattern("dd MMM yyyy");

    private ReminderTemplateUtil() {
    }

    public static String render(String template, Invoice invoice) {
        String source = (template != null && !template.isBlank()) ? template : DEFAULT_TEMPLATE;
        return source
                .replace("{{clientName}}", safe(invoice.getClient().getName()))
                .replace("{{invoiceNumber}}", safe(invoice.getInvoiceNumber()))
                .replace("{{issueDate}}", invoice.getIssueDate() != null ? invoice.getIssueDate().format(DATE_FORMAT) : "")
                .replace("{{dueDate}}", invoice.getDueDate() != null ? invoice.getDueDate().format(DATE_FORMAT) : "")
                .replace("{{grandTotal}}", invoice.getGrandTotal() != null ? invoice.getGrandTotal().toPlainString() : "0.00")
                .replace("{{businessName}}", safe(invoice.getUser().getBusinessName()));
    }

    private static String safe(String value) {
        return value == null ? "" : value;
    }
}

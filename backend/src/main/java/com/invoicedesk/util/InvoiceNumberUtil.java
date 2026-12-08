package com.invoicedesk.util;

/**
 * Generates sequential per-user invoice numbers in the format INV-YYYY-0001.
 */
public final class InvoiceNumberUtil {

    private InvoiceNumberUtil() {
    }

    public static String prefixForYear(int year) {
        return "INV-" + year + "-";
    }

    public static String nextInvoiceNumber(int year, String lastInvoiceNumber) {
        String prefix = prefixForYear(year);
        int nextSequence = 1;
        if (lastInvoiceNumber != null && lastInvoiceNumber.startsWith(prefix)) {
            String suffix = lastInvoiceNumber.substring(prefix.length());
            try {
                nextSequence = Integer.parseInt(suffix) + 1;
            } catch (NumberFormatException ignored) {
                nextSequence = 1;
            }
        }
        return prefix + String.format("%04d", nextSequence);
    }
}

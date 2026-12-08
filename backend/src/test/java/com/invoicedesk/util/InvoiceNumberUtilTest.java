package com.invoicedesk.util;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class InvoiceNumberUtilTest {

    @Test
    void generatesFirstInvoiceNumberForYear() {
        assertEquals("INV-2026-0001", InvoiceNumberUtil.nextInvoiceNumber(2026, null));
    }

    @Test
    void incrementsSequenceFromLastInvoiceNumber() {
        assertEquals("INV-2026-0002", InvoiceNumberUtil.nextInvoiceNumber(2026, "INV-2026-0001"));
        assertEquals("INV-2026-0100", InvoiceNumberUtil.nextInvoiceNumber(2026, "INV-2026-0099"));
    }

    @Test
    void resetsSequenceWhenYearChanges() {
        assertEquals("INV-2027-0001", InvoiceNumberUtil.nextInvoiceNumber(2027, "INV-2026-0045"));
    }
}

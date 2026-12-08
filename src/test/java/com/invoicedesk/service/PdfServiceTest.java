package com.invoicedesk.service;

import com.invoicedesk.entity.*;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.*;

class PdfServiceTest {

    @Test
    void generatesValidPdfDocumentWithBankDetailsAndLineItems() {
        User seller = new User();
        seller.setBusinessName("Meera Design Studio");
        seller.setAddress("42 MG Road, Pune");
        seller.setState("Maharashtra");
        seller.setGstin("27AADCM1234F1Z5");
        seller.setEmail("meera@designstudio.in");
        seller.setBankName("HDFC Bank");
        seller.setAccountNumber("50200012345678");
        seller.setIfscCode("HDFC0000123");
        seller.setUpiId("meera@okhdfcbank");

        Client client = new Client();
        client.setName("Horizon Retail LLP");
        client.setAddress("18 Indiranagar, Bengaluru");
        client.setState("Karnataka");
        client.setEmail("accounts@horizonretail.in");

        Invoice invoice = new Invoice();
        invoice.setUser(seller);
        invoice.setClient(client);
        invoice.setInvoiceNumber("INV-2026-0012");
        invoice.setIssueDate(LocalDate.of(2026, 12, 1));
        invoice.setDueDate(LocalDate.of(2026, 12, 15));
        invoice.setGstRate(new BigDecimal("18.00"));
        invoice.setIntraState(false);
        invoice.setSubtotal(new BigDecimal("25000.00"));
        invoice.setCgstAmount(new BigDecimal("0.00"));
        invoice.setSgstAmount(new BigDecimal("0.00"));
        invoice.setIgstAmount(new BigDecimal("4500.00"));
        invoice.setTotalTax(new BigDecimal("4500.00"));
        invoice.setGrandTotal(new BigDecimal("29500.00"));
        invoice.setStatus(InvoiceStatus.PENDING);
        invoice.setNotes("Net 14 days payment terms.");

        InvoiceItem item = new InvoiceItem();
        item.setDescription("Brand Identity & Design System");
        item.setQuantity(new BigDecimal("1"));
        item.setRate(new BigDecimal("25000.00"));
        item.setAmount(new BigDecimal("25000.00"));
        invoice.addItem(item);

        PdfService pdfService = new PdfService(null);
        byte[] pdf = pdfService.generateInvoicePdf(invoice);

        assertNotNull(pdf);
        assertTrue(pdf.length > 1000);
        String header = new String(pdf, 0, 5, StandardCharsets.US_ASCII);
        assertEquals("%PDF-", header);
    }
}

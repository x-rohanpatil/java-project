package com.invoicedesk.service;

import com.invoicedesk.entity.Client;
import com.invoicedesk.entity.Invoice;
import com.invoicedesk.entity.InvoiceItem;
import com.invoicedesk.entity.InvoiceStatus;
import com.invoicedesk.entity.User;
import com.invoicedesk.util.IndianAmountInWordsUtil;
import com.lowagie.text.*;
import com.lowagie.text.pdf.PdfPCell;
import com.lowagie.text.pdf.PdfPTable;
import com.lowagie.text.pdf.PdfWriter;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.awt.Color;
import java.io.ByteArrayOutputStream;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.format.DateTimeFormatter;
import java.util.Base64;

/**
 * Generates clean, printable GST Tax Invoice PDFs using OpenPDF.
 * Uses "Rs." prefix so standard Type1 Helvetica fonts render cleanly across all platforms.
 */
@Service
public class PdfService {

    private static final Logger log = LoggerFactory.getLogger(PdfService.class);
    private static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter.ofPattern("dd MMM yyyy");

    private static final Color INK = new Color(31, 36, 33);
    private static final Color MUTED = new Color(98, 102, 97);
    private static final Color BORDER = new Color(216, 211, 200);
    private static final Color PAPER_TINT = new Color(248, 246, 241);
    private static final Color ACCENT = new Color(154, 52, 18);

    private final InvoiceService invoiceService;

    public PdfService(InvoiceService invoiceService) {
        this.invoiceService = invoiceService;
    }

    @Transactional(readOnly = true)
    public PdfDocumentResult generateInvoicePdfForUser(Long userId, Long invoiceId) {
        Invoice invoice = invoiceService.getInvoiceEntity(userId, invoiceId);
        return new PdfDocumentResult(invoice.getInvoiceNumber(), generateInvoicePdf(invoice));
    }

    public record PdfDocumentResult(String invoiceNumber, byte[] bytes) {
    }

    public byte[] generateInvoicePdf(Invoice invoice) {
        try (ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            Document document = new Document(PageSize.A4, 36, 36, 36, 36);
            PdfWriter.getInstance(document, out);
            document.open();

            User seller = invoice.getUser();
            Client client = invoice.getClient();

            Font titleFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 20, INK);
            Font headingFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 11, INK);
            Font labelFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 9, MUTED);
            Font bodyFont = FontFactory.getFont(FontFactory.HELVETICA, 9.5f, INK);
            Font boldBodyFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 9.5f, INK);
            Font smallFont = FontFactory.getFont(FontFactory.HELVETICA, 8.5f, MUTED);
            Font accentBold = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 10.5f, ACCENT);

            // Header Table: Seller details (left) + Invoice Metadata (right)
            PdfPTable header = new PdfPTable(new float[]{1.4f, 1.0f});
            header.setWidthPercentage(100);
            header.setSpacingAfter(16);

            PdfPCell sellerCell = new PdfPCell();
            sellerCell.setBorder(Rectangle.NO_BORDER);
            sellerCell.setPadding(0);

            Image logo = tryLoadLogo(seller.getLogoBase64());
            if (logo != null) {
                logo.scaleToFit(90, 42);
                logo.setSpacingAfter(6);
                sellerCell.addElement(logo);
            }

            Paragraph bizPara = new Paragraph(safe(seller.getBusinessName()), headingFont);
            bizPara.setSpacingAfter(2);
            sellerCell.addElement(bizPara);
            if (hasText(seller.getAddress())) {
                sellerCell.addElement(new Paragraph(seller.getAddress(), bodyFont));
            }
            sellerCell.addElement(new Paragraph("State: " + safe(seller.getState()), bodyFont));
            if (hasText(seller.getGstin())) {
                sellerCell.addElement(new Paragraph("GSTIN: " + seller.getGstin(), boldBodyFont));
            }
            sellerCell.addElement(new Paragraph("Email: " + safe(seller.getEmail()), smallFont));
            header.addCell(sellerCell);

            PdfPCell metaCell = new PdfPCell();
            metaCell.setBorder(Rectangle.NO_BORDER);
            metaCell.setHorizontalAlignment(Element.ALIGN_RIGHT);
            metaCell.setPadding(0);

            Paragraph docTitle = new Paragraph("TAX INVOICE", titleFont);
            docTitle.setAlignment(Element.ALIGN_RIGHT);
            metaCell.addElement(docTitle);

            Paragraph invNo = new Paragraph(invoice.getInvoiceNumber(), accentBold);
            invNo.setAlignment(Element.ALIGN_RIGHT);
            invNo.setSpacingAfter(6);
            metaCell.addElement(invNo);

            addRightLine(metaCell, "Issue Date: " + invoice.getIssueDate().format(DATE_FORMAT), bodyFont);
            addRightLine(metaCell, "Due Date: " + invoice.getDueDate().format(DATE_FORMAT), bodyFont);
            addRightLine(metaCell, "Status: " + invoice.getStatus().name(), boldBodyFont);
            header.addCell(metaCell);
            document.add(header);

            // Bill To & Supply Info Box
            PdfPTable partyTable = new PdfPTable(new float[]{1.3f, 1.0f});
            partyTable.setWidthPercentage(100);
            partyTable.setSpacingAfter(16);

            PdfPCell billTo = new PdfPCell();
            billTo.setBackgroundColor(PAPER_TINT);
            billTo.setBorderColor(BORDER);
            billTo.setPadding(10);
            billTo.addElement(new Paragraph("BILL TO", labelFont));
            Paragraph clientName = new Paragraph(safe(client.getName()), boldBodyFont);
            clientName.setSpacingBefore(3);
            billTo.addElement(clientName);
            if (hasText(client.getAddress())) {
                billTo.addElement(new Paragraph(client.getAddress(), bodyFont));
            }
            billTo.addElement(new Paragraph("State: " + safe(client.getState()), bodyFont));
            if (hasText(client.getGstin())) {
                billTo.addElement(new Paragraph("GSTIN: " + client.getGstin(), bodyFont));
            }
            billTo.addElement(new Paragraph("Email: " + safe(client.getEmail()), smallFont));
            if (hasText(client.getPhone())) {
                billTo.addElement(new Paragraph("Phone: " + client.getPhone(), smallFont));
            }
            partyTable.addCell(billTo);

            PdfPCell supplyCell = new PdfPCell();
            supplyCell.setBackgroundColor(PAPER_TINT);
            supplyCell.setBorderColor(BORDER);
            supplyCell.setPadding(10);
            supplyCell.addElement(new Paragraph("TAX & SUPPLY SUMMARY", labelFont));
            Paragraph supplyLine = new Paragraph("Place of Supply: " + safe(client.getState()), bodyFont);
            supplyLine.setSpacingBefore(3);
            supplyCell.addElement(supplyLine);
            supplyCell.addElement(new Paragraph(
                    invoice.isIntraState()
                            ? "Tax Regime: Intra-State (CGST + SGST)"
                            : "Tax Regime: Inter-State (IGST)",
                    bodyFont));
            supplyCell.addElement(new Paragraph(
                    "GST Rate: " + formatRate(invoice.getGstRate()) + "%", boldBodyFont));
            if (invoice.getStatus() == InvoiceStatus.PAID && invoice.getPaymentDate() != null) {
                Paragraph paidNote = new Paragraph(
                        "Paid on " + invoice.getPaymentDate().format(DATE_FORMAT)
                                + " via " + invoice.getPaymentMode(),
                        accentBold);
                paidNote.setSpacingBefore(6);
                supplyCell.addElement(paidNote);
            }
            partyTable.addCell(supplyCell);
            document.add(partyTable);

            // Line Items Table
            PdfPTable itemTable = new PdfPTable(new float[]{0.45f, 3.1f, 0.7f, 1.0f, 1.15f});
            itemTable.setWidthPercentage(100);
            itemTable.setSpacingAfter(14);

            addHeaderCell(itemTable, "#", Element.ALIGN_CENTER);
            addHeaderCell(itemTable, "Description", Element.ALIGN_LEFT);
            addHeaderCell(itemTable, "Qty", Element.ALIGN_RIGHT);
            addHeaderCell(itemTable, "Rate (Rs.)", Element.ALIGN_RIGHT);
            addHeaderCell(itemTable, "Amount (Rs.)", Element.ALIGN_RIGHT);

            int index = 1;
            for (InvoiceItem item : invoice.getItems()) {
                Color rowBg = (index % 2 == 0) ? PAPER_TINT : Color.WHITE;
                addBodyCell(itemTable, String.valueOf(index), Element.ALIGN_CENTER, rowBg, bodyFont);
                addBodyCell(itemTable, safe(item.getDescription()), Element.ALIGN_LEFT, rowBg, bodyFont);
                addBodyCell(itemTable, formatQty(item.getQuantity()), Element.ALIGN_RIGHT, rowBg, bodyFont);
                addBodyCell(itemTable, formatMoney(item.getRate()), Element.ALIGN_RIGHT, rowBg, bodyFont);
                addBodyCell(itemTable, formatMoney(item.getAmount()), Element.ALIGN_RIGHT, rowBg, boldBodyFont);
                index++;
            }
            document.add(itemTable);

            // Totals & Amount in Words Row
            PdfPTable summaryRow = new PdfPTable(new float[]{1.25f, 1.0f});
            summaryRow.setWidthPercentage(100);
            summaryRow.setSpacingAfter(16);

            PdfPCell wordsCell = new PdfPCell();
            wordsCell.setBorder(Rectangle.NO_BORDER);
            wordsCell.setPaddingRight(14);
            wordsCell.addElement(new Paragraph("AMOUNT IN WORDS", labelFont));
            Paragraph wordsPara = new Paragraph(
                    IndianAmountInWordsUtil.convert(invoice.getGrandTotal()), boldBodyFont);
            wordsPara.setSpacingBefore(3);
            wordsCell.addElement(wordsPara);
            summaryRow.addCell(wordsCell);

            PdfPTable totalsTable = new PdfPTable(new float[]{1.2f, 1.0f});
            totalsTable.setWidthPercentage(100);
            addTotalRow(totalsTable, "Subtotal", "Rs. " + formatMoney(invoice.getSubtotal()), bodyFont);
            if (invoice.isIntraState()) {
                String halfRate = formatRate(invoice.getGstRate().divide(new BigDecimal("2"), 2, RoundingMode.HALF_UP));
                addTotalRow(totalsTable, "CGST (" + halfRate + "%)",
                        "Rs. " + formatMoney(invoice.getCgstAmount()), bodyFont);
                addTotalRow(totalsTable, "SGST (" + halfRate + "%)",
                        "Rs. " + formatMoney(invoice.getSgstAmount()), bodyFont);
            } else {
                addTotalRow(totalsTable, "IGST (" + formatRate(invoice.getGstRate()) + "%)",
                        "Rs. " + formatMoney(invoice.getIgstAmount()), bodyFont);
            }
            addTotalRow(totalsTable, "Total Tax", "Rs. " + formatMoney(invoice.getTotalTax()), boldBodyFont);

            PdfPCell grandLabel = new PdfPCell(new Phrase("Grand Total", headingFont));
            grandLabel.setBackgroundColor(PAPER_TINT);
            grandLabel.setBorderColor(BORDER);
            grandLabel.setPadding(7);
            totalsTable.addCell(grandLabel);

            PdfPCell grandVal = new PdfPCell(new Phrase("Rs. " + formatMoney(invoice.getGrandTotal()), accentBold));
            grandVal.setHorizontalAlignment(Element.ALIGN_RIGHT);
            grandVal.setBackgroundColor(PAPER_TINT);
            grandVal.setBorderColor(BORDER);
            grandVal.setPadding(7);
            totalsTable.addCell(grandVal);

            PdfPCell totalsWrapper = new PdfPCell(totalsTable);
            totalsWrapper.setBorder(Rectangle.NO_BORDER);
            totalsWrapper.setPadding(0);
            summaryRow.addCell(totalsWrapper);
            document.add(summaryRow);

            // Bank / UPI Details & Notes
            if (hasPaymentDetails(seller) || hasText(invoice.getNotes())) {
                PdfPTable footerInfo = new PdfPTable(new float[]{1.0f, 1.0f});
                footerInfo.setWidthPercentage(100);
                footerInfo.setSpacingAfter(14);

                PdfPCell bankCell = new PdfPCell();
                bankCell.setBorderColor(BORDER);
                bankCell.setPadding(10);
                bankCell.addElement(new Paragraph("PAYMENT DETAILS", labelFont));
                if (hasText(seller.getBankName())) {
                    bankCell.addElement(new Paragraph("Bank: " + seller.getBankName(), bodyFont));
                }
                if (hasText(seller.getAccountNumber())) {
                    bankCell.addElement(new Paragraph("Account No: " + seller.getAccountNumber(), bodyFont));
                }
                if (hasText(seller.getIfscCode())) {
                    bankCell.addElement(new Paragraph("IFSC: " + seller.getIfscCode(), bodyFont));
                }
                if (hasText(seller.getUpiId())) {
                    bankCell.addElement(new Paragraph("UPI ID: " + seller.getUpiId(), boldBodyFont));
                }
                if (!hasPaymentDetails(seller)) {
                    bankCell.addElement(new Paragraph("Contact " + safe(seller.getEmail()) + " for payment instructions.", smallFont));
                }
                footerInfo.addCell(bankCell);

                PdfPCell notesCell = new PdfPCell();
                notesCell.setBorderColor(BORDER);
                notesCell.setPadding(10);
                notesCell.addElement(new Paragraph("NOTES", labelFont));
                notesCell.addElement(new Paragraph(
                        hasText(invoice.getNotes()) ? invoice.getNotes() : "Thank you for your business.",
                        bodyFont));
                footerInfo.addCell(notesCell);
                document.add(footerInfo);
            }

            Paragraph signOff = new Paragraph("This is a computer-generated invoice issued via InvoiceDesk.", smallFont);
            signOff.setAlignment(Element.ALIGN_CENTER);
            document.add(signOff);

            document.close();
            return out.toByteArray();
        } catch (Exception ex) {
            throw new IllegalStateException("Failed to generate invoice PDF", ex);
        }
    }

    private Image tryLoadLogo(String logoBase64) {
        if (!hasText(logoBase64)) {
            return null;
        }
        try {
            String raw = logoBase64.contains(",")
                    ? logoBase64.substring(logoBase64.indexOf(',') + 1)
                    : logoBase64;
            byte[] bytes = Base64.getDecoder().decode(raw.trim());
            return Image.getInstance(bytes);
        } catch (Exception ex) {
            log.warn("Skipping invalid logo image during PDF export: {}", ex.getMessage());
            return null;
        }
    }

    private void addRightLine(PdfPCell cell, String text, Font font) {
        Paragraph p = new Paragraph(text, font);
        p.setAlignment(Element.ALIGN_RIGHT);
        cell.addElement(p);
    }

    private void addHeaderCell(PdfPTable table, String text, int alignment) {
        Font headerFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 9, Color.WHITE);
        PdfPCell cell = new PdfPCell(new Phrase(text, headerFont));
        cell.setBackgroundColor(INK);
        cell.setBorderColor(INK);
        cell.setHorizontalAlignment(alignment);
        cell.setPadding(7);
        table.addCell(cell);
    }

    private void addBodyCell(PdfPTable table, String text, int alignment, Color bg, Font font) {
        PdfPCell cell = new PdfPCell(new Phrase(text, font));
        cell.setBackgroundColor(bg);
        cell.setBorderColor(BORDER);
        cell.setHorizontalAlignment(alignment);
        cell.setPadding(6);
        table.addCell(cell);
    }

    private void addTotalRow(PdfPTable table, String label, String value, Font font) {
        PdfPCell left = new PdfPCell(new Phrase(label, font));
        left.setBorderColor(BORDER);
        left.setPadding(5);
        table.addCell(left);

        PdfPCell right = new PdfPCell(new Phrase(value, font));
        right.setHorizontalAlignment(Element.ALIGN_RIGHT);
        right.setBorderColor(BORDER);
        right.setPadding(5);
        table.addCell(right);
    }

    private boolean hasPaymentDetails(User seller) {
        return hasText(seller.getBankName())
                || hasText(seller.getAccountNumber())
                || hasText(seller.getIfscCode())
                || hasText(seller.getUpiId());
    }

    private boolean hasText(String value) {
        return value != null && !value.isBlank();
    }

    private String safe(String value) {
        return value == null ? "" : value;
    }

    private String formatMoney(BigDecimal value) {
        return (value == null ? BigDecimal.ZERO : value).setScale(2, RoundingMode.HALF_UP).toPlainString();
    }

    private String formatQty(BigDecimal qty) {
        if (qty == null) {
            return "0";
        }
        BigDecimal stripped = qty.stripTrailingZeros();
        return stripped.scale() < 0 ? stripped.setScale(0, RoundingMode.HALF_UP).toPlainString() : stripped.toPlainString();
    }

    private String formatRate(BigDecimal rate) {
        if (rate == null) {
            return "0";
        }
        BigDecimal stripped = rate.stripTrailingZeros();
        return stripped.scale() < 0 ? stripped.setScale(0, RoundingMode.HALF_UP).toPlainString() : stripped.toPlainString();
    }
}

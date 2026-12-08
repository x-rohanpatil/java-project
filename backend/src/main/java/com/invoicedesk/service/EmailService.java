package com.invoicedesk.service;

import com.invoicedesk.dto.EmailSendResponse;
import com.invoicedesk.entity.Invoice;
import jakarta.mail.internet.MimeMessage;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Handles sending invoice PDFs and payment reminder emails.
 * Never throws uncaught SMTP errors to crash the application or scheduler.
 */
@Service
public class EmailService {

    private static final Logger log = LoggerFactory.getLogger(EmailService.class);

    private final JavaMailSender mailSender;
    private final PdfService pdfService;
    private final InvoiceService invoiceService;
    private final String fromAddress;

    public EmailService(
            JavaMailSender mailSender,
            PdfService pdfService,
            InvoiceService invoiceService,
            @Value("${app.mail.from}") String fromAddress) {
        this.mailSender = mailSender;
        this.pdfService = pdfService;
        this.invoiceService = invoiceService;
        this.fromAddress = fromAddress;
    }

    @Transactional(readOnly = true)
    public EmailSendResponse sendInvoiceWithPdf(Long userId, Long invoiceId, String customMessage) {
        Invoice invoice = invoiceService.getInvoiceEntity(userId, invoiceId);
        String recipient = invoice.getClient().getEmail();
        String subject = "Invoice " + invoice.getInvoiceNumber() + " from " + invoice.getUser().getBusinessName();
        String body = (customMessage != null && !customMessage.isBlank())
                ? customMessage
                : String.format(
                        "Dear %s,\n\nPlease find attached invoice %s for Rs. %s, due on %s.\n\nThank you,\n%s",
                        invoice.getClient().getName(),
                        invoice.getInvoiceNumber(),
                        invoice.getGrandTotal().toPlainString(),
                        invoice.getDueDate(),
                        invoice.getUser().getBusinessName());

        try {
            byte[] pdfBytes = pdfService.generateInvoicePdf(invoice);
            MimeMessage message = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(message, true, "UTF-8");
            helper.setFrom(fromAddress);
            helper.setTo(recipient);
            helper.setSubject(subject);
            helper.setText(body, false);
            helper.addAttachment(invoice.getInvoiceNumber() + ".pdf", new ByteArrayResource(pdfBytes));

            mailSender.send(message);
            log.info("Sent invoice PDF {} to {}", invoice.getInvoiceNumber(), recipient);
            return new EmailSendResponse(true, recipient, "Invoice PDF emailed to " + recipient);
        } catch (Exception ex) {
            log.error("Failed to email invoice PDF {} to {}: {}", invoice.getInvoiceNumber(), recipient, ex.getMessage());
            return new EmailSendResponse(false, recipient,
                    "Email could not be delivered (SMTP unavailable): " + ex.getMessage());
        }
    }

    /**
     * Sends a plain text reminder email and returns null on success or the error message on failure.
     */
    public String sendReminderEmail(String recipient, String subject, String body) {
        try {
            SimpleMailMessage mail = new SimpleMailMessage();
            mail.setFrom(fromAddress);
            mail.setTo(recipient);
            mail.setSubject(subject);
            mail.setText(body);
            mailSender.send(mail);
            log.info("Sent reminder email '{}' to {}", subject, recipient);
            return null;
        } catch (Exception ex) {
            log.error("Failed to send reminder email '{}' to {}: {}", subject, recipient, ex.getMessage());
            return ex.getMessage();
        }
    }
}

package com.invoicedesk.config;

import com.invoicedesk.entity.*;
import com.invoicedesk.repository.ClientRepository;
import com.invoicedesk.repository.InvoiceRepository;
import com.invoicedesk.repository.ReminderLogRepository;
import com.invoicedesk.repository.UserRepository;
import com.invoicedesk.util.GstCalculatorUtil;
import com.invoicedesk.util.InvoiceNumberUtil;
import com.invoicedesk.util.ReminderTemplateUtil;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * Populates a realistic demo workspace (1 user, 5 clients, 15 mixed-status invoices)
 * on startup when the demo user does not already exist.
 */
@Component
@ConditionalOnProperty(name = "app.seed.enabled", havingValue = "true", matchIfMissing = true)
public class DataSeeder implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(DataSeeder.class);

    private final UserRepository userRepository;
    private final ClientRepository clientRepository;
    private final InvoiceRepository invoiceRepository;
    private final ReminderLogRepository reminderLogRepository;
    private final PasswordEncoder passwordEncoder;

    public DataSeeder(
            UserRepository userRepository,
            ClientRepository clientRepository,
            InvoiceRepository invoiceRepository,
            ReminderLogRepository reminderLogRepository,
            PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.clientRepository = clientRepository;
        this.invoiceRepository = invoiceRepository;
        this.reminderLogRepository = reminderLogRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    @Transactional
    public void run(String... args) {
        String demoEmail = "aarav@pixelcraft.in";
        if (userRepository.existsByEmail(demoEmail)) {
            return;
        }

        User user = new User();
        user.setEmail(demoEmail);
        user.setPassword(passwordEncoder.encode("demo1234"));
        user.setFullName("Aarav Kulkarni");
        user.setBusinessName("PixelCraft Digital Studio");
        user.setAddress("304 Bhandarkar Road, Deccan Gymkhana, Pune 411004");
        user.setState("Maharashtra");
        user.setGstin("27AABCP4512K1Z8");
        user.setBankName("HDFC Bank");
        user.setAccountNumber("50200048192011");
        user.setIfscCode("HDFC0000148");
        user.setUpiId("pixelcraft@okhdfcbank");
        user.setDefaultReminderTemplate(ReminderTemplateUtil.DEFAULT_TEMPLATE);
        user = userRepository.save(user);

        Client c1 = createClient(user, "Sahyadri Foods Pvt Ltd", "accounts@sahyadrifoods.in",
                "+91 98230 11223", "Plot 14, MIDC Satpur, Nashik", "Maharashtra", "27AADCS7812M1Z3");
        Client c2 = createClient(user, "Deccan Cloud Systems", "billing@deccancloud.in",
                "+91 98450 44556", "22 100ft Road, Indiranagar, Bengaluru", "Karnataka", "29AABCD9012L1Z7");
        Client c3 = createClient(user, "Indus Logistics LLP", "finance@induslogistics.in",
                "+91 98110 77889", "45 Okhla Phase III, New Delhi", "Delhi", "07AABCI5511Q1Z9");
        Client c4 = createClient(user, "Narmada Solar Works", "ap@narmadasolar.in",
                "+91 98250 33445", "18 CG Road, Navrangpura, Ahmedabad", "Gujarat", "24AABCN3344R1Z2");
        Client c5 = createClient(user, "Kaveri Craft Exports", "payables@kavericraft.in",
                "+91 98400 66778", "9 Cathedral Road, Gopalapuram, Chennai", "Tamil Nadu", "33AABCK8822P1Z4");

        LocalDate today = LocalDate.now();
        int seq = 0;

        // 8 PAID invoices spread across last 6 months for realistic chart data
        saveSeedInvoice(user, c1, nextNo(today, ++seq), today.minusMonths(5).withDayOfMonth(5),
                today.minusMonths(5).withDayOfMonth(19), "18", InvoiceStatus.PAID,
                today.minusMonths(5).withDayOfMonth(17), PaymentMode.BANK_TRANSFER,
                List.of(new LineSpec("E-commerce Storefront Setup", "1", "22000")));

        saveSeedInvoice(user, c2, nextNo(today, ++seq), today.minusMonths(4).withDayOfMonth(8),
                today.minusMonths(4).withDayOfMonth(22), "18", InvoiceStatus.PAID,
                today.minusMonths(4).withDayOfMonth(20), PaymentMode.BANK_TRANSFER,
                List.of(new LineSpec("Cloud Dashboard UI Design", "1", "34000"),
                        new LineSpec("Component Audit", "6", "1500")));

        saveSeedInvoice(user, c3, nextNo(today, ++seq), today.minusMonths(3).withDayOfMonth(10),
                today.minusMonths(3).withDayOfMonth(24), "18", InvoiceStatus.PAID,
                today.minusMonths(3).withDayOfMonth(23), PaymentMode.UPI,
                List.of(new LineSpec("Fleet Tracking Web Portal", "1", "28000")));

        saveSeedInvoice(user, c4, nextNo(today, ++seq), today.minusMonths(2).withDayOfMonth(4),
                today.minusMonths(2).withDayOfMonth(18), "12", InvoiceStatus.PAID,
                today.minusMonths(2).withDayOfMonth(16), PaymentMode.BANK_TRANSFER,
                List.of(new LineSpec("Monitoring App Frontend", "1", "31000"),
                        new LineSpec("Responsive QA Testing", "5", "1200")));

        saveSeedInvoice(user, c1, nextNo(today, ++seq), today.minusMonths(1).withDayOfMonth(6),
                today.minusMonths(1).withDayOfMonth(20), "18", InvoiceStatus.PAID,
                today.minusMonths(1).withDayOfMonth(19), PaymentMode.UPI,
                List.of(new LineSpec("Monthly Design Retainer", "1", "25000")));

        saveSeedInvoice(user, c5, nextNo(today, ++seq), today.minusMonths(1).withDayOfMonth(14),
                today.minusMonths(1).withDayOfMonth(28), "5", InvoiceStatus.PAID,
                today.minusMonths(1).withDayOfMonth(27), PaymentMode.CASH,
                List.of(new LineSpec("Product Catalog Photography & Layout", "1", "19000")));

        saveSeedInvoice(user, c2, nextNo(today, ++seq), today.withDayOfMonth(1),
                today.withDayOfMonth(Math.min(today.lengthOfMonth(), 15)), "18", InvoiceStatus.PAID,
                today.minusDays(2), PaymentMode.UPI,
                List.of(new LineSpec("API Documentation Portal", "1", "24000")));

        saveSeedInvoice(user, c1, nextNo(today, ++seq), today.minusDays(6),
                today.plusDays(8), "18", InvoiceStatus.PAID,
                today.minusDays(1), PaymentMode.BANK_TRANSFER,
                List.of(new LineSpec("Landing Page Redesign", "1", "18500")));

        // 3 PENDING invoices (including due in 3 days and due today for easy reminder testing)
        saveSeedInvoice(user, c3, nextNo(today, ++seq), today.minusDays(11),
                today.plusDays(3), "18", InvoiceStatus.PENDING, null, null,
                List.of(new LineSpec("Shipment Analytics Module", "1", "26000")));

        saveSeedInvoice(user, c4, nextNo(today, ++seq), today.minusDays(14),
                today, "12", InvoiceStatus.PENDING, null, null,
                List.of(new LineSpec("Dealer Onboarding Microsite", "1", "16000")));

        saveSeedInvoice(user, c5, nextNo(today, ++seq), today.minusDays(3),
                today.plusDays(11), "18", InvoiceStatus.PENDING, null, null,
                List.of(new LineSpec("Export Order Form Integration", "1", "14500")));

        // 2 OVERDUE invoices
        Invoice overdue1 = saveSeedInvoice(user, c2, nextNo(today, ++seq), today.minusDays(26),
                today.minusDays(12), "18", InvoiceStatus.OVERDUE, null, null,
                List.of(new LineSpec("Kubernetes Console UX Refresh", "1", "38000")));

        saveSeedInvoice(user, c4, nextNo(today, ++seq), today.minusDays(17),
                today.minusDays(3), "18", InvoiceStatus.OVERDUE, null, null,
                List.of(new LineSpec("Solar Quote Calculator Widget", "1", "21000")));

        // 2 DRAFT invoices
        saveSeedInvoice(user, c1, nextNo(today, ++seq), today,
                today.plusDays(14), "18", InvoiceStatus.DRAFT, null, null,
                List.of(new LineSpec("Packaging Artwork Suite", "4", "4500")));

        saveSeedInvoice(user, c5, nextNo(today, ++seq), today,
                today.plusDays(14), "0", InvoiceStatus.DRAFT, null, null,
                List.of(new LineSpec("Export Advisory Consultation", "3", "3500")));

        // Seed 2 reminder log entries on the 12-day overdue invoice so history UI shows realistic records
        seedReminderLog(overdue1, ReminderType.BEFORE_DUE, ReminderStatus.SENT,
                today.minusDays(15).atTime(9, 0));
        seedReminderLog(overdue1, ReminderType.ON_DUE, ReminderStatus.SENT,
                today.minusDays(12).atTime(9, 0));

        log.info("Seeded demo user ({}), 5 clients, and 15 mixed-status invoices.", demoEmail);
    }

    private record LineSpec(String description, String qty, String rate) {
    }

    private Client createClient(
            User user, String name, String email, String phone, String address, String state, String gstin) {
        Client c = new Client();
        c.setUser(user);
        c.setName(name);
        c.setEmail(email);
        c.setPhone(phone);
        c.setAddress(address);
        c.setState(state);
        c.setGstin(gstin);
        return clientRepository.save(c);
    }

    private String nextNo(LocalDate issueDate, int seq) {
        return InvoiceNumberUtil.prefixForYear(issueDate.getYear()) + String.format("%04d", seq);
    }

    private Invoice saveSeedInvoice(
            User user,
            Client client,
            String invoiceNumber,
            LocalDate issueDate,
            LocalDate dueDate,
            String gstRateStr,
            InvoiceStatus status,
            LocalDate paymentDate,
            PaymentMode paymentMode,
            List<LineSpec> specs) {

        Invoice inv = new Invoice();
        inv.setUser(user);
        inv.setClient(client);
        inv.setInvoiceNumber(invoiceNumber);
        inv.setIssueDate(issueDate);
        inv.setDueDate(dueDate);
        inv.setStatus(status);
        inv.setPaymentDate(paymentDate);
        inv.setPaymentMode(paymentMode);
        inv.setRemindersEnabled(true);
        inv.setReminderTemplate(ReminderTemplateUtil.DEFAULT_TEMPLATE);
        inv.setNotes("Please quote the invoice number on bank transfers.");

        List<BigDecimal> amounts = new ArrayList<>();
        for (LineSpec spec : specs) {
            BigDecimal qty = new BigDecimal(spec.qty());
            BigDecimal rate = new BigDecimal(spec.rate());
            BigDecimal amt = GstCalculatorUtil.calculateLineAmount(qty, rate);

            InvoiceItem item = new InvoiceItem();
            item.setDescription(spec.description());
            item.setQuantity(qty);
            item.setRate(rate);
            item.setAmount(amt);
            inv.addItem(item);
            amounts.add(amt);
        }

        GstCalculatorUtil.GstBreakdown gst = GstCalculatorUtil.calculate(
                amounts, new BigDecimal(gstRateStr), user.getState(), client.getState());
        inv.setGstRate(gst.gstRate());
        inv.setIntraState(gst.intraState());
        inv.setSubtotal(gst.subtotal());
        inv.setCgstAmount(gst.cgstAmount());
        inv.setSgstAmount(gst.sgstAmount());
        inv.setIgstAmount(gst.igstAmount());
        inv.setTotalTax(gst.totalTax());
        inv.setGrandTotal(gst.grandTotal());

        return invoiceRepository.save(inv);
    }

    private void seedReminderLog(
            Invoice invoice, ReminderType type, ReminderStatus status, LocalDateTime sentAt) {
        ReminderLog logEntry = new ReminderLog();
        logEntry.setInvoice(invoice);
        logEntry.setReminderType(type);
        logEntry.setStatus(status);
        logEntry.setRecipientEmail(invoice.getClient().getEmail());
        logEntry.setSubject("Payment Reminder: Invoice " + invoice.getInvoiceNumber());
        logEntry.setSentAt(sentAt);
        reminderLogRepository.save(logEntry);
    }
}

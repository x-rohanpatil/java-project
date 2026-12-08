# InvoiceDesk

InvoiceDesk is a full-stack GST invoicing, payment tracking, and automated email reminder application built for Indian freelancers using Java 17, Spring Boot 3, OpenPDF, MySQL/H2, and plain HTML/CSS/JavaScript.

## Features Implemented
- **Authentication & Business Profile**: Registration, login, BCrypt password hashing, stateless JWT sessions, per-user data isolation, bank/UPI details, and optional business logo upload.
- **Client Management**: Full CRUD for clients with a delete guard blocking removal of clients who have existing invoices.
- **GST Invoices**: Sequential per-user numbering (`INV-2026-0001`), 0/5/12/18/28% GST slabs, automatic Intra-State (`CGST + SGST`) vs Inter-State (`IGST`) split, exact `BigDecimal` 2-decimal rounding, `DRAFT`/`PENDING`/`PAID`/`OVERDUE` lifecycle, edit lock after issuing/payment, and search/filtering.
- **PDF Generation & Emailing**: Printable A4 tax invoice PDFs via OpenPDF with seller logo, GST breakdown, Indian Rupee amount in words, bank/UPI details, and direct email-with-PDF support.
- **Automated Reminders**: Daily `@Scheduled` job sending reminders 3 days before due date, on the due date, and every 3 days after (maximum 3 overdue reminders), backed by a `reminder_logs` table to prevent duplicates and isolate SMTP errors.
- **Dashboard**: Monthly earnings, pending & overdue totals, status counts, 6-month Chart.js income bar chart, and top overdue clients table.

---

## Tech Stack
- **Backend**: Java 17, Spring Boot 3.3.5, Spring Web, Spring Data JPA, Spring Security (JWT), Spring Validation, Spring Mail, `@Scheduled`
- **Database**: MySQL 8 (default) or H2 in-memory (`h2` profile)
- **PDF**: OpenPDF 2.0.3
- **Frontend**: HTML5, CSS3, Vanilla JavaScript, Chart.js (CDN)
- **Build & Test**: Maven, JUnit 5, Mockito

---

## Environment Variables

| Variable | Default | Purpose |
|---|---|---|
| `SERVER_PORT` | `8080` | HTTP server port |
| `DB_URL` | `jdbc:mysql://localhost:3306/invoicedesk?createDatabaseIfNotExist=true&useSSL=false&allowPublicKeyRetrieval=true` | MySQL JDBC URL |
| `DB_USERNAME` | `root` | MySQL username |
| `DB_PASSWORD` | `root` | MySQL password |
| `JWT_SECRET` | Dev fallback (32+ chars) | HMAC-SHA256 secret for signing JWTs |
| `JWT_EXPIRATION_MS` | `86400000` | JWT validity (24 hours) |
| `MAIL_HOST` | `localhost` | SMTP host |
| `MAIL_PORT` | `1025` | SMTP port |
| `MAIL_USERNAME` | empty | SMTP username (optional) |
| `MAIL_PASSWORD` | empty | SMTP password (optional) |
| `MAIL_SMTP_AUTH` | `false` | Enable SMTP authentication |
| `MAIL_SMTP_STARTTLS` | `false` | Enable STARTTLS |
| `MAIL_FROM` | `noreply@invoicedesk.local` | Sender email address |
| `REMINDER_CRON` | `0 0 9 * * *` | Daily reminder job schedule (09:00 AM) |
| `SEED_ENABLED` | `true` | Seeds demo user, 5 clients, and 15 invoices |

---

## Quick Start (H2 Local Profile)
No MySQL setup required.

In PowerShell (note the quotes around `-D...` because PowerShell splits unquoted dotted `-D` flags):

```powershell
mvn spring-boot:run "-Dspring-boot.run.profiles=h2"
```

Or using an environment variable / packaged JAR:

```powershell
$env:SPRING_PROFILES_ACTIVE="h2"
mvn spring-boot:run
```

```powershell
java -jar target\invoicedesk-1.0.0.jar --spring.profiles.active=h2
```

Open `http://localhost:8080` in your browser.
- **Demo Credentials**: `aarav@pixelcraft.in` / `demo1234` (also available via the **Use seeded demo credentials** button on `/login.html`).
- **H2 Console** (while running with `h2` profile): `http://localhost:8080/h2-console` (JDBC URL: `jdbc:h2:mem:invoicedesk`, User: `sa`, Password empty).

## Running with MySQL
1. Ensure MySQL 8 is running locally.
2. Set environment variables (PowerShell example):
   ```powershell
   $env:DB_USERNAME="root"
   $env:DB_PASSWORD="your_mysql_password"
   $env:JWT_SECRET="YourStrongSecretKeyAtLeast32CharactersLong!"
   mvn spring-boot:run
   ```
   Hibernate `ddl-auto=update` creates/updates the schema automatically, and `DataSeeder` seeds the demo workspace if `aarav@pixelcraft.in` does not yet exist.

---

## Running Tests
```bash
mvn test
```
Includes JUnit 5 + Mockito unit tests for GST calculation, Indian amount-in-words, invoice numbering, client delete guards, invoice status rules, PDF generation, reminder scheduling milestones, and a full Spring Boot H2 integration test.

---

## How to Test the Reminder Job
1. **From the UI**: Sign in and click **Run reminder check** on `Dashboard`, then open seeded pending/overdue invoices to inspect the **Reminder History** table (`SENT` or `FAILED` with safe error logging when SMTP is offline).
2. **With a Local Fake SMTP Server (Recommended for Live Demo)**:
   Run Mailpit or MailHog (`localhost:1025` SMTP, web UI on `localhost:8025`) or configure Gmail/Mailtrap via `MAIL_HOST`, `MAIL_PORT`, `MAIL_USERNAME`, `MAIL_PASSWORD`, `MAIL_SMTP_AUTH=true`, `MAIL_SMTP_STARTTLS=true`.
3. **Testing Specific Dates via API**:
   ```bash
   curl -X POST "http://localhost:8080/api/reminders/run?runDate=2026-12-09" \
     -H "Authorization: Bearer <TOKEN>"
   ```
   Running the same date twice will not send duplicate emails because `ReminderLog` checks `(invoice_id, reminder_type)` uniqueness.

---

## Assumptions
1. **Default Tax Rate & Rounding**: If `gstRate` is omitted, 18% is used; only 0, 5, 12, 18, and 28 are accepted. Line amounts and taxes use `BigDecimal` with `RoundingMode.HALF_UP` to 2 decimal places (`sgst = totalTax - cgst` so `cgst + sgst == totalTax` even on odd paise).
2. **Reminder Milestones**: Evaluated at exact offsets from `dueDate`: `-3` (`BEFORE_DUE`), `0` (`ON_DUE`), `+3` (`OVERDUE_1`), `+6` (`OVERDUE_2`), and `+9` (`OVERDUE_3`), stopping after 3 overdue reminders.
3. **PDF Currency Label**: PDFs render amounts with `Rs.` so standard OpenPDF Helvetica fonts display reliably without missing Unicode glyphs.
4. **Logo Storage**: Uploaded PNG/JPEG logos are stored as base64 data strings on the `User` profile so no external file server is required.

---

## Project Structure & 5-Member Viva Split

```text
src/main/java/com/invoicedesk/
├── config/       SecurityConfig, DataSeeder
├── controller/   AuthController, ProfileController, ClientController, InvoiceController, DashboardController, ReminderController
├── dto/          Request and response DTOs with Bean Validation
├── entity/       User, Client, Invoice, InvoiceItem, ReminderLog + enums
├── exception/    GlobalExceptionHandler + custom exceptions
├── repository/   Spring Data JPA repositories
├── scheduler/    ReminderScheduler (@Scheduled)
├── security/     JwtService, JwtAuthenticationFilter, CustomUserDetailsService, SecurityUtils
├── service/      AuthService, ProfileService, ClientService, InvoiceService, PdfService, EmailService, ReminderService, DashboardService
└── util/         GstCalculatorUtil, InvoiceNumberUtil, IndianAmountInWordsUtil, ReminderTemplateUtil
```

### Suggested Module Split for 5 Team Members
1. **Member 1 - Auth, Security & User Profile**: `User`, `SecurityConfig`, `JwtService`, `JwtAuthenticationFilter`, `AuthService`, `ProfileService`, `AuthController`, `ProfileController`, `login.html`, `register.html`, `settings.html`.
2. **Member 2 - Client Management & Data Seeding**: `Client`, `ClientRepository`, `ClientService`, `ClientController`, `DataSeeder`, `clients.html`, client delete guard & unit tests.
3. **Member 3 - Invoice Engine & GST Math**: `Invoice`, `InvoiceItem`, `GstCalculatorUtil`, `InvoiceNumberUtil`, `InvoiceService`, `InvoiceController`, `invoices.html`, `invoice-builder.html`, GST & numbering tests.
4. **Member 4 - PDF Export & Email Delivery**: `IndianAmountInWordsUtil`, `PdfService`, `EmailService`, `invoice-detail.html`, OpenPDF tests.
5. **Member 5 - Reminder Scheduler, Dashboard & Landing UI**: `ReminderLog`, `ReminderScheduler`, `ReminderService`, `ReminderController`, `DashboardService`, `DashboardController`, `index.html`, `dashboard.html`, Chart.js integration & scheduler tests.

See [API.md](API.md) for full request/response examples.

# InvoiceDesk

InvoiceDesk is a full-stack GST invoicing application for Indian freelancers. The repository is deliberately split into a **frontend** and a **backend** so each part is easy to explain and maintain.

## Repository organization

```text
InvoiceDesk/
├── backend/                         # Java 17 + Spring Boot application
│   ├── pom.xml                      # Maven dependencies and build configuration
│   └── src/
│       ├── main/java/com/invoicedesk/
│       │   ├── config/              # Security and application startup configuration
│       │   ├── controller/          # REST API endpoints
│       │   ├── dto/                 # Request/response objects
│       │   ├── entity/              # JPA database entities
│       │   ├── exception/            # API exception handling
│       │   ├── repository/           # Spring Data database access
│       │   ├── scheduler/            # Scheduled reminder jobs
│       │   ├── security/             # JWT authentication and user security
│       │   ├── service/              # Business logic
│       │   └── util/                 # GST, invoice-number, and formatting helpers
│       ├── main/resources/           # Spring configuration files
│       └── test/                     # JUnit 5 and Mockito tests
├── frontend/                        # HTML, CSS, and vanilla JavaScript UI
├── docs/API.md                      # API request/response documentation
└── .gitignore
```

The frontend is kept outside the Java source tree. During a Maven build, the backend copies `frontend/` into the Spring Boot static-resource directory, so the packaged application still serves the UI and API from one server.

## Backend framework explained

The backend uses **Spring Boot 3.3.5**, which is built on the **Spring Framework**. Spring Boot provides auto-configuration, dependency management, an embedded web server, and application startup. Maven manages dependencies and creates the runnable JAR.

### Request flow

```text
Browser frontend
      ↓ HTTP + JSON + JWT token
Controller  →  Service  →  Repository  →  MySQL/H2 database
    ↓              ↓             ↓
 DTO validation  business rules  Spring Data JPA/Hibernate
```

- **Controller**: Receives HTTP requests, validates input, and returns JSON/PDF responses.
- **DTO**: Defines safe API input/output shapes instead of exposing database entities directly.
- **Service**: Contains business rules such as GST calculations, invoice status changes, reminders, email delivery, and PDF generation.
- **Repository**: Uses Spring Data JPA interfaces to query and save entities.
- **Entity**: Maps Java classes such as `User`, `Client`, `Invoice`, and `ReminderLog` to database tables using JPA annotations.
- **Security**: Spring Security protects endpoints; a JWT is created during login and checked by `JwtAuthenticationFilter` on later requests.
- **Configuration**: `SecurityConfig` defines security rules and the filter chain. `DataSeeder` creates demo data when enabled.
- **Scheduler**: Spring’s `@Scheduled` support runs the daily reminder process using the configured cron expression.

### Main technologies

- Java 17
- Spring Boot 3.3.5
- Spring Web for REST APIs
- Spring Data JPA + Hibernate for persistence
- Spring Security + JJWT for stateless authentication
- Spring Validation for request validation
- Spring Mail for invoice/reminder emails
- OpenPDF for invoice PDF generation
- MySQL 8 or H2 for local testing
- JUnit 5, Mockito, and Spring Boot Test

## Features

- User registration/login with BCrypt password hashing and JWT sessions
- Business profile, bank/UPI details, and optional logo
- Client CRUD with invoice deletion protection
- GST invoices with 0%, 5%, 12%, 18%, and 28% rates
- Intra-state CGST/SGST and inter-state IGST calculation
- PDF invoice generation and email delivery
- Scheduled payment reminders with duplicate protection
- Dashboard totals, status counts, and six-month income chart

## Run locally

From the repository root, use the backend Maven project:

```powershell
cd backend
mvn spring-boot:run "-Dspring-boot.run.profiles=h2"
```

Then open `http://localhost:8080`. The H2 profile requires no MySQL setup and serves the frontend copied from `../frontend`.

### Local email testing with MailHog

The H2 profile is configured to use a local MailHog SMTP server at `localhost:1025`. Start MailHog with Docker before testing invoice emails or reminders:

```powershell
docker run -d --name mailhog -p 1025:1025 -p 8025:8025 mailhog/mailhog
```

Open the MailHog inbox at `http://localhost:8025`. Emails sent by InvoiceDesk will appear there without being delivered to real recipients. If the container already exists, start it with:

```powershell
docker start mailhog
```

After starting MailHog, restart InvoiceDesk and use **Run reminder check** or **Email PDF**. A `Connection refused: localhost:1025` error means MailHog is not running or port `1025` is unavailable.

For a packaged JAR:

```powershell
cd backend
mvn clean package
java -jar target\invoicedesk-1.0.0.jar --spring.profiles.active=h2
```

For MySQL, set `DB_URL`, `DB_USERNAME`, `DB_PASSWORD`, and a production `JWT_SECRET` before running `mvn spring-boot:run` from `backend/`.

## Demo account

- Email: `aarav@pixelcraft.in`
- Password: `demo1234`

## Testing

```powershell
cd backend
mvn test
```

The tests cover GST calculations, invoice numbering, invoice status rules, client deletion guards, PDF generation, reminder scheduling, and the H2 integration flow.

See [docs/API.md](docs/API.md) for API examples and environment variables.

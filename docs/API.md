# InvoiceDesk API Reference

Base URL: `http://localhost:8080`

All endpoints except `/api/auth/**` require the `Authorization: Bearer <token>` header.

---

## 1. Authentication

### Register
`POST /api/auth/register`

```json
{
  "email": "meera@studio.in",
  "password": "password123",
  "fullName": "Meera Nair",
  "businessName": "Nair Design Studio",
  "state": "Maharashtra",
  "address": "42 FC Road, Pune",
  "gstin": "27AADCN1234F1Z5"
}
```
Response (`201 Created`): returns `{ "token": "...", "tokenType": "Bearer", "user": { ... } }`.

### Login
`POST /api/auth/login`

```json
{
  "email": "aarav@pixelcraft.in",
  "password": "demo1234"
}
```
Response (`200 OK`): returns `{ "token": "...", "tokenType": "Bearer", "user": { ... } }`.

---

## 2. Profile & Settings

- `GET /api/profile` - Fetch the logged-in user's business, bank/UPI, logo, and default reminder template.
- `PUT /api/profile` - Update profile fields:
```json
{
  "fullName": "Aarav Kulkarni",
  "businessName": "PixelCraft Digital Studio",
  "state": "Maharashtra",
  "address": "304 Bhandarkar Road, Pune",
  "gstin": "27AABCP4512K1Z8",
  "bankName": "HDFC Bank",
  "accountNumber": "50200048192011",
  "ifscCode": "HDFC0000148",
  "upiId": "pixelcraft@okhdfcbank",
  "logoBase64": "",
  "defaultReminderTemplate": "Dear {{clientName}}, ..."
}
```

---

## 3. Clients

- `GET /api/clients` - List all clients for the current user (includes `invoiceCount`).
- `GET /api/clients/{id}` - Get a single client.
- `POST /api/clients` - Create a client (`name`, `email`, `state` required; `phone`, `address`, `gstin` optional).
- `PUT /api/clients/{id}` - Update an existing client.
- `DELETE /api/clients/{id}` - Delete a client (`409 Conflict` if the client has any invoices).

---

## 4. Invoices

- `GET /api/invoices` - List & filter invoices. Optional query params:
  - `clientId` (Long)
  - `status` (`DRAFT`, `PENDING`, `PAID`, `OVERDUE`)
  - `fromDate` (`YYYY-MM-DD`)
  - `toDate` (`YYYY-MM-DD`)
  - `search` (matches invoice number or client name)
- `GET /api/invoices/{id}` - Get invoice details, line items, `amountInWords`, and `reminderLogs`.
- `POST /api/invoices` - Create an invoice (auto-generates `INV-YYYY-0001` per user and computes CGST+SGST or IGST):
```json
{
  "clientId": 1,
  "issueDate": "2026-12-06",
  "dueDate": "2026-12-20",
  "gstRate": 18,
  "notes": "Net 14 days",
  "saveAsDraft": false,
  "remindersEnabled": true,
  "items": [
    { "description": "Backend API Development", "quantity": 10, "rate": 1500 }
  ]
}
```
- `PUT /api/invoices/{id}` - Update a `DRAFT` invoice (`400 Bad Request` if not `DRAFT`).
- `POST /api/invoices/{id}/issue` - Transition a `DRAFT` invoice to `PENDING` (or `OVERDUE` if due date already passed).
- `POST /api/invoices/{id}/pay` - Mark a `PENDING` or `OVERDUE` invoice as `PAID`:
```json
{
  "paymentDate": "2026-12-06",
  "paymentMode": "UPI"
}
```
  Allowed `paymentMode` values: `UPI`, `BANK_TRANSFER`, `CASH`, `OTHER`.
- `PATCH /api/invoices/{id}/reminders` - Enable/disable reminders and edit the invoice email template:
```json
{
  "remindersEnabled": true,
  "reminderTemplate": "Dear {{clientName}}, friendly reminder for {{invoiceNumber}}..."
}
```
- `DELETE /api/invoices/{id}` - Delete a non-paid invoice (`400 Bad Request` if `PAID`).
- `GET /api/invoices/{id}/pdf` - Download invoice as `application/pdf`.
- `POST /api/invoices/{id}/email` - Email the invoice PDF to the client (`{ "message": "optional custom note" }`).

---

## 5. Reminders & Dashboard

- `GET /api/reminders/invoice/{invoiceId}` - Fetch reminder delivery history for an invoice.
- `POST /api/reminders/run?runDate=2026-12-06` - Manually trigger the daily overdue refresh + reminder dispatch job (`runDate` defaults to today).
- `GET /api/dashboard` - Returns `thisMonthEarnings`, `totalPending`, `totalOverdue`, `statusCounts`, `monthlyIncome` (last 6 months), and `topOverdueClients`.

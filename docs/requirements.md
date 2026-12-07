# MediCare Hospital Management Platform — Requirements Specification

## 1. Functional Overview
MediCare is a multi-role hospital operations platform supporting 7 user roles with strict backend RBAC enforcement:
1. **Admin**: System governance, user/role management, departments, hospital services, staff, hospital settings, analytics, and audit logs.
2. **Receptionist**: Patient registration, appointment booking/rescheduling/check-in, reminders, and billing/payment desk.
3. **Doctor**: Consultation queue, patient clinical history, vital signs, diagnosis/treatment notes, e-prescriptions, and lab test ordering.
4. **Nurse**: Ward & bed admissions, vital signs recording, nursing care notes, and viewing physician medication instructions.
5. **Pharmacist**: Medicine inventory, FEFO batch tracking, expiry/low-stock alerts, stock adjustments, and POS dispensing/billing.
6. **Laboratory Technician**: Diagnostic catalog, test request workflow (`REQUESTED` -> `SAMPLE_COLLECTED` -> `PROCESSING` -> `COMPLETED` -> `DELIVERED`), result entry, report attachments, and PDF lab reports.
7. **Patient**: Self-registration, personal portal dashboard, appointment booking/cancellation, viewing prescriptions/medical records/lab reports/invoices, and downloading PDFs.

## 2. Security & Privacy Requirements
- Stateless JWT authentication with BCrypt password hashing (strength 12).
- Method-level and URL-level authorization in Spring Security (`@PreAuthorize`).
- Strict record-ownership enforcement for `PATIENT` role across patient profiles, documents, appointments, prescriptions, lab reports, and invoices.
- File upload restrictions: max 10MB, allow-listed extensions (`pdf`, `png`, `jpg`, `jpeg`, `webp`), MIME check, and path-traversal prevention.
- Audit logging (`audit_logs`) for authentication, role changes, clinical entries, pharmacy dispensing, and financial transactions.
- Fictional test data only during development/demonstration.

## 3. External Integration Notes
- **Online Payment Gateway**: Controlled via `PAYMENT_GATEWAY_ENABLED`, `PAYMENT_GATEWAY_PROVIDER`, `PAYMENT_GATEWAY_KEY`, and `PAYMENT_GATEWAY_SECRET`. When unconfigured, `ONLINE` payments are rejected rather than simulated, while Cash, Card POS, and UPI UTR desk recordings remain functional.
- **Email / SMTP**: Password reset tokens are persisted in `password_reset_tokens` (30-minute expiry); configure Spring Mail / SMTP credentials in production to dispatch reset emails externally.

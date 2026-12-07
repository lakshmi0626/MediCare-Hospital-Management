# MediCare – Hospital Management Platform

A full-stack, production-oriented Hospital Management System built with **React + Vite + Tailwind CSS**, **Java 21 + Spring Boot 3.5 + Spring Security (JWT & BCrypt)**, **PostgreSQL**, **Flyway**, and **OpenPDF**.

## Features & Modules
- **7 Role-Based Portals**: Admin, Receptionist, Doctor, Nurse, Pharmacist, Laboratory Technician, and Patient.
- **Patient Management**: Auto-generated IDs (`PAT-YYYY-XXXX`), search/filtering, medical history, vitals, prescriptions, invoices, and authorized medical document upload/download.
- **Doctor & Scheduling**: Doctor directory, department assignment, consultation fees, and weekly slot configuration.
- **Appointments**: Dynamic slot availability, transactional + DB-indexed double-booking prevention, rescheduling, status pipeline, and in-portal reminders.
- **Doctor Consultation**: Patient history review, vitals entry, diagnosis/treatment notes, multi-item e-prescriptions, and lab test ordering.
- **Pharmacy & Inventory**: Medicine catalog, FEFO batch tracking, low-stock & expiry alerts, stock adjustments, and sales billing preventing over-dispensing.
- **Laboratory**: Diagnostic test catalog, sample collection tracking, workflow statuses, result entry, report attachments, and PDF lab reports.
- **Billing & Payments**: Itemized invoices (Consultation/Lab/Pharmacy/Service), discount & tax calculation, Cash/Card/UPI recording, transparent Online Gateway configuration guard, refunds, and downloadable PDF invoices.
- **Reports & Analytics**: Recharts visualizations, date-filtered clinical/financial/stock reports, and CSV/PDF exports.

## Demo Accounts (Fictional Data)
| Role | Username | Password |
| :--- | :--- | :--- |
| Admin | `admin` | `Admin@123` |
| Receptionist | `receptionist` | `Reception@123` |
| Doctor | `dr.sharma` | `Doctor@123` |
| Nurse | `nurse.anita` | `Nurse@123` |
| Pharmacist | `pharmacist` | `Pharma@123` |
| Lab Tech | `labtech` | `LabTech@123` |
| Patient | `patient.rahul` | `Patient@123` |

## Running with Docker Compose
1. Copy `.env.example` to `.env` and update secrets.
2. Run:
```bash
docker compose up --build -d
```
- Frontend: `http://localhost:3000`
- Backend API: `http://localhost:8080`
- Swagger UI: `http://localhost:8080/swagger-ui.html`

## Running Locally (Development)
### 1. Database
Create a PostgreSQL database `medicare_hms` and set environment variables (`DB_URL`, `DB_USERNAME`, `DB_PASSWORD`, `JWT_SECRET`):
```powershell
$env:DB_URL="jdbc:postgresql://localhost:5432/medicare_hms"
$env:DB_USERNAME="postgres"
$env:DB_PASSWORD="your_postgres_password"
```
Flyway automatically runs `V1__init_schema.sql` and `DataSeeder` seeds the demo dataset on first startup.

### 2. Backend
```bash
cd backend
mvn spring-boot:run
```

### 3. Frontend
```bash
cd frontend
npm install
npm run dev
```
Open `http://localhost:5173`.

## Running Tests
### Backend (Unit, Repository, Integration, Security, Conflicts, Billing, PDFs)
```bash
cd backend
mvn test
```
### Frontend (Vitest + React Testing Library)
```bash
cd frontend
npm test
npm run build
```

## Documentation
- [Architecture Overview](docs/architecture.md)
- [Database Design](docs/database-design.md)
- [API Documentation](docs/api-documentation.md)
- [Security & Operations Checklist](docs/security-and-operations.md)

## External Integration Notes
- **Online Payment Gateway**: Set `PAYMENT_GATEWAY_ENABLED=true`, `PAYMENT_GATEWAY_PROVIDER`, `PAYMENT_GATEWAY_KEY`, and `PAYMENT_GATEWAY_SECRET` to integrate a live gateway. Until configured, `ONLINE` checkouts are explicitly blocked while `CASH`, `CARD`, and `UPI` desk payments operate normally.
- **Database Backups**: Schedule `pg_dump -Fc medicare_hms > medicare_backup_$(date +%F).dump` via cron or managed PostgreSQL snapshots.

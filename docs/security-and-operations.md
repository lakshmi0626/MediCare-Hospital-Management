# MediCare Security & Operations Guide

## Environment & Secrets Checklist
- Set a strong 256-bit+ `JWT_SECRET` in `.env` before production deployment.
- Configure `DB_URL`, `DB_USERNAME`, and `DB_PASSWORD` for PostgreSQL; Flyway automatically executes `V1__init_schema.sql`.
- Restrict `CORS_ALLOWED_ORIGINS` to trusted frontend origins (comma-separated).
- Set `UPLOAD_DIR` to persistent storage with non-executable permissions; uploads are restricted to PDF, PNG, JPG, JPEG, and WEBP up to 10 MB.

## Role-Based Access Control (RBAC)
| Role | Primary Modules |
| :--- | :--- |
| `ADMIN` | User & role administration, audit logs, departments, services, hospital settings, all modules |
| `RECEPTIONIST` | Patient registration, appointment booking/scheduling, billing & desk payments |
| `DOCTOR` | Consultation records, vitals review, prescriptions, lab requests, appointments |
| `NURSE` | Patient vitals, ward/bed admissions, nursing care notes |
| `PHARMACIST` | Medicine catalog, FEFO batch stock, low-stock/expiry alerts, pharmacy POS sales |
| `LAB_TECH` | Lab test queue, sample tracking, diagnostic results & report uploads |
| `PATIENT` | Self-service profile, own appointments, prescriptions, lab reports, and invoices |

## Verification Commands
```bash
# Backend unit & integration tests (H2 PostgreSQL-compatibility mode)
cd backend && mvn test -B

# Frontend Vitest suite & Vite production build
cd frontend && npm test && npm run build
```

## Database Backup & Recovery
```bash
pg_dump -Fc "$DB_URL" > medicare_backup_$(date +%F).dump
pg_restore --clean --if-exists -d "$DB_URL" medicare_backup_YYYY-MM-DD.dump
```

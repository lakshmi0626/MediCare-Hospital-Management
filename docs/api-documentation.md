# MediCare REST API Documentation

Interactive Swagger / OpenAPI UI is available when the backend is running at:
- **Swagger UI**: `http://localhost:8080/swagger-ui.html`
- **OpenAPI JSON**: `http://localhost:8080/v3/api-docs`

## Endpoint Groups
- **Auth & Profile**: `/api/auth/login`, `/api/auth/register`, `/api/auth/forgot-password`, `/api/auth/reset-password`, `/api/auth/me`, `/api/profile`, `/api/profile/password`
- **Admin & Setup**: `/api/admin/users`, `/api/admin/audit-logs`, `/api/departments`, `/api/hospital-services`, `/api/hospital-settings`, `/api/staff`
- **Patients**: `/api/patients`, `/api/patients/{id}`, `/api/patients/{id}/history`, `/api/patients/{id}/documents`, `/api/patients/documents/{docId}/download`
- **Doctors**: `/api/doctors`, `/api/doctors/{id}/availability`, `/api/doctors/{id}/slots`
- **Appointments**: `/api/appointments`, `/api/appointments/{id}/reschedule`, `/api/appointments/{id}/status`, `/api/appointments/{id}/reminder`
- **Clinical & Nurse**: `/api/clinical/medical-records`, `/api/clinical/vitals`, `/api/prescriptions`, `/api/prescriptions/{id}/pdf`, `/api/admissions`
- **Pharmacy**: `/api/pharmacy/medicines`, `/api/pharmacy/batches`, `/api/pharmacy/stock-adjust`, `/api/pharmacy/alerts`, `/api/pharmacy/sales`
- **Laboratory**: `/api/lab/catalog`, `/api/lab/requests`, `/api/lab/requests/{id}/status`, `/api/lab/requests/{id}/results`, `/api/lab/requests/{id}/pdf`
- **Billing & Payments**: `/api/billing/gateway-status`, `/api/billing/invoices`, `/api/billing/invoices/{id}/pdf`, `/api/billing/payments`, `/api/billing/invoices/{id}/refund`
- **Dashboards & Reports**: `/api/dashboard`, `/api/reports/analytics`, `/api/reports/export/csv`, `/api/reports/export/pdf`, `/api/notifications`

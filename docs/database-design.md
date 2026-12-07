# MediCare Database Design (PostgreSQL)

## Core Tables
- **Identity & Governance**: `roles`, `users`, `password_reset_tokens`, `audit_logs`, `notifications`
- **Hospital Setup**: `departments`, `hospital_settings`, `hospital_services`, `staff`
- **Patients & Clinical**: `patients`, `patient_documents`, `doctors`, `doctor_availability`, `appointments`, `medical_records`, `vital_signs`, `prescriptions`, `prescription_items`, `admissions`
- **Pharmacy**: `medicines`, `medicine_batches`, `pharmacy_sales`, `pharmacy_sale_items`
- **Laboratory**: `lab_test_catalog`, `lab_tests`, `lab_results`
- **Billing**: `invoices`, `invoice_items`, `payments`

## Key Constraints & Indexes
- `uq_active_doctor_slot`: Partial unique index preventing concurrent/duplicate active bookings for the same doctor, date, and start time.
- `uq_doctor_day_time`: Prevents duplicate availability schedules for a doctor on the same day and start time.
- `uq_medicine_batch`: Ensures batch numbers are unique per medicine.
- Performance indexes on `patients(phone, full_name)`, `appointments(appointment_date, patient_id, status)`, `invoices(patient_id, status)`, `audit_logs(created_at DESC)`, and `notifications(user_id, read_flag)`.

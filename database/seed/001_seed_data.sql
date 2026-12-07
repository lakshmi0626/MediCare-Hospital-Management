-- MediCare Hospital Management System - Fictional Seed Data SQL
-- Note: The Spring Boot DataSeeder also initializes BCrypt-hashed demo users and rich relational records on first startup.

INSERT INTO roles (name, description) VALUES
    ('ADMIN', 'Hospital System Administrator'),
    ('RECEPTIONIST', 'Front Desk & Appointment Coordinator'),
    ('DOCTOR', 'Attending Physician'),
    ('NURSE', 'Clinical Nursing Staff'),
    ('PHARMACIST', 'Hospital Pharmacist'),
    ('LAB_TECH', 'Laboratory Technician'),
    ('PATIENT', 'Registered Patient Portal User')
ON CONFLICT (name) DO NOTHING;

INSERT INTO hospital_settings (
    hospital_name, tagline, address, phone, email, website,
    registration_number, gst_number, default_tax_rate, currency_symbol
) VALUES (
    'MediCare Multi-Specialty Hospital',
    'Compassionate Care, Clinical Excellence',
    '42 Health Avenue, Indiranagar, Bengaluru, Karnataka 560038',
    '+91 80 4100 8000',
    'care@medicare-hms.example',
    'https://medicare-hms.example',
    'KA-BLR-HOSP-2026-0142',
    '29AABCM1234F1Z5',
    5.00,
    'INR'
);

INSERT INTO departments (name, code, description, head_doctor_name, location, phone, active) VALUES
    ('Cardiology', 'CARD', 'Heart & Vascular Care Center', 'Dr. Arvind Sharma', 'Block A, Floor 2', '+91 80 4100 8101', TRUE),
    ('General Medicine', 'GMED', 'Internal & Preventive Medicine', 'Dr. Meera Nair', 'Block A, Floor 1', '+91 80 4100 8102', TRUE),
    ('Orthopedics', 'ORTH', 'Bone, Joint & Trauma Surgery', 'Dr. Vikram Rao', 'Block B, Floor 1', '+91 80 4100 8103', TRUE),
    ('Pediatrics', 'PEDI', 'Neonatal & Child Healthcare', 'Dr. Priya Menon', 'Block B, Floor 2', '+91 80 4100 8104', TRUE),
    ('Neurology', 'NEUR', 'Brain & Spine Institute', 'Dr. Karthik Iyer', 'Block C, Floor 3', '+91 80 4100 8105', TRUE)
ON CONFLICT (code) DO NOTHING;

package com.medicare.config;

import com.medicare.entity.*;
import com.medicare.repository.*;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;

@Component
public class DataSeeder implements CommandLineRunner {

    private final RoleRepository roleRepository;
    private final UserRepository userRepository;
    private final DepartmentRepository departmentRepository;
    private final HospitalSettingsRepository settingsRepository;
    private final HospitalServiceRepository serviceRepository;
    private final DoctorRepository doctorRepository;
    private final DoctorAvailabilityRepository availabilityRepository;
    private final StaffRepository staffRepository;
    private final PatientRepository patientRepository;
    private final AppointmentRepository appointmentRepository;
    private final MedicalRecordRepository medicalRecordRepository;
    private final VitalSignsRepository vitalSignsRepository;
    private final PrescriptionRepository prescriptionRepository;
    private final MedicineRepository medicineRepository;
    private final MedicineBatchRepository batchRepository;
    private final PharmacySaleRepository saleRepository;
    private final LabTestCatalogRepository labCatalogRepository;
    private final LabTestRepository labTestRepository;
    private final LabResultRepository labResultRepository;
    private final InvoiceRepository invoiceRepository;
    private final PaymentRepository paymentRepository;
    private final AdmissionRepository admissionRepository;
    private final NotificationRepository notificationRepository;
    private final AuditLogRepository auditLogRepository;
    private final PasswordEncoder passwordEncoder;

    public DataSeeder(
            RoleRepository roleRepository,
            UserRepository userRepository,
            DepartmentRepository departmentRepository,
            HospitalSettingsRepository settingsRepository,
            HospitalServiceRepository serviceRepository,
            DoctorRepository doctorRepository,
            DoctorAvailabilityRepository availabilityRepository,
            StaffRepository staffRepository,
            PatientRepository patientRepository,
            AppointmentRepository appointmentRepository,
            MedicalRecordRepository medicalRecordRepository,
            VitalSignsRepository vitalSignsRepository,
            PrescriptionRepository prescriptionRepository,
            MedicineRepository medicineRepository,
            MedicineBatchRepository batchRepository,
            PharmacySaleRepository saleRepository,
            LabTestCatalogRepository labCatalogRepository,
            LabTestRepository labTestRepository,
            LabResultRepository labResultRepository,
            InvoiceRepository invoiceRepository,
            PaymentRepository paymentRepository,
            AdmissionRepository admissionRepository,
            NotificationRepository notificationRepository,
            AuditLogRepository auditLogRepository,
            PasswordEncoder passwordEncoder) {
        this.roleRepository = roleRepository;
        this.userRepository = userRepository;
        this.departmentRepository = departmentRepository;
        this.settingsRepository = settingsRepository;
        this.serviceRepository = serviceRepository;
        this.doctorRepository = doctorRepository;
        this.availabilityRepository = availabilityRepository;
        this.staffRepository = staffRepository;
        this.patientRepository = patientRepository;
        this.appointmentRepository = appointmentRepository;
        this.medicalRecordRepository = medicalRecordRepository;
        this.vitalSignsRepository = vitalSignsRepository;
        this.prescriptionRepository = prescriptionRepository;
        this.medicineRepository = medicineRepository;
        this.batchRepository = batchRepository;
        this.saleRepository = saleRepository;
        this.labCatalogRepository = labCatalogRepository;
        this.labTestRepository = labTestRepository;
        this.labResultRepository = labResultRepository;
        this.invoiceRepository = invoiceRepository;
        this.paymentRepository = paymentRepository;
        this.admissionRepository = admissionRepository;
        this.notificationRepository = notificationRepository;
        this.auditLogRepository = auditLogRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    @Transactional
    public void run(String... args) {
        if (roleRepository.count() > 0) {
            return;
        }

        // 1. Roles
        Role adminRole = roleRepository.save(new Role(RoleName.ADMIN, "Hospital System Administrator"));
        Role recepRole = roleRepository.save(new Role(RoleName.RECEPTIONIST, "Front Desk & Appointment Coordinator"));
        Role docRole = roleRepository.save(new Role(RoleName.DOCTOR, "Attending Physician"));
        Role nurseRole = roleRepository.save(new Role(RoleName.NURSE, "Clinical Nursing Staff"));
        Role pharmaRole = roleRepository.save(new Role(RoleName.PHARMACIST, "Hospital Pharmacist"));
        Role labRole = roleRepository.save(new Role(RoleName.LAB_TECH, "Laboratory Technician"));
        Role patientRole = roleRepository.save(new Role(RoleName.PATIENT, "Registered Patient Portal User"));

        // 2. Hospital Settings
        HospitalSettings settings = new HospitalSettings();
        settings.setHospitalName("MediCare Multi-Specialty Hospital");
        settings.setTagline("Compassionate Care, Clinical Excellence");
        settings.setAddress("42 Health Avenue, Indiranagar, Bengaluru, Karnataka 560038");
        settings.setPhone("+91 80 4100 8000");
        settings.setEmail("care@medicare-hms.example");
        settings.setWebsite("https://medicare-hms.example");
        settings.setRegistrationNumber("KA-BLR-HOSP-2026-0142");
        settings.setGstNumber("29AABCM1234F1Z5");
        settings.setDefaultTaxRate(new BigDecimal("5.00"));
        settings.setCurrencySymbol("INR");
        settingsRepository.save(settings);

        // 3. Departments
        Department card = createDept("Cardiology", "CARD", "Heart & Vascular Care Center", "Dr. Arvind Sharma", "Block A, Floor 2", "+91 80 4100 8101");
        Department genMed = createDept("General Medicine", "GMED", "Internal & Preventive Medicine", "Dr. Meera Nair", "Block A, Floor 1", "+91 80 4100 8102");
        Department ortho = createDept("Orthopedics", "ORTH", "Bone, Joint & Trauma Surgery", "Dr. Vikram Rao", "Block B, Floor 1", "+91 80 4100 8103");
        Department pedia = createDept("Pediatrics", "PEDI", "Neonatal & Child Healthcare", "Dr. Priya Menon", "Block B, Floor 2", "+91 80 4100 8104");
        Department neuro = createDept("Neurology", "NEUR", "Brain & Spine Institute", "Dr. Karthik Iyer", "Block C, Floor 3", "+91 80 4100 8105");

        // 4. Hospital Services
        createService("SRV-001", "ECG 12-Lead", "Diagnostics", card, new BigDecimal("450.00"), "Standard 12-lead electrocardiogram");
        createService("SRV-002", "Digital X-Ray Chest", "Radiology", ortho, new BigDecimal("650.00"), "Chest PA view digital radiograph");
        createService("SRV-003", "Ultrasound Abdomen", "Radiology", genMed, new BigDecimal("1400.00"), "Whole abdomen sonography");
        createService("SRV-004", "Emergency Wound Dressing", "Procedures", genMed, new BigDecimal("350.00"), "Sterile dressing & primary care");
        createService("SRV-005", "Physiotherapy Session", "Rehabilitation", ortho, new BigDecimal("800.00"), "45-minute guided physiotherapy");

        // 5. Users
        User adminUser = createUser("admin", "admin@medicare.example", "Admin@123", "Sanjay Kulkarni", "+91 98450 10001", adminRole);
        User recepUser = createUser("receptionist", "reception@medicare.example", "Reception@123", "Kavya Deshmukh", "+91 98450 10002", recepRole);
        User docUser1 = createUser("dr.sharma", "dr.sharma@medicare.example", "Doctor@123", "Dr. Arvind Sharma", "+91 98450 10003", docRole);
        User docUser2 = createUser("dr.nair", "dr.nair@medicare.example", "Doctor@123", "Dr. Meera Nair", "+91 98450 10004", docRole);
        User nurseUser = createUser("nurse.anita", "nurse.anita@medicare.example", "Nurse@123", "Anita Joseph", "+91 98450 10005", nurseRole);
        User pharmaUser = createUser("pharmacist", "pharmacy@medicare.example", "Pharma@123", "Rohan Verma", "+91 98450 10006", pharmaRole);
        User labUser = createUser("labtech", "lab@medicare.example", "LabTech@123", "Deepak Shetty", "+91 98450 10007", labRole);
        User patUser1 = createUser("patient.rahul", "rahul.mehta@example.com", "Patient@123", "Rahul Mehta", "+91 98450 20001", patientRole);

        // 6. Doctors & Availability
        Doctor doc1 = createDoctor("DOC-2026-0001", docUser1, card, "Dr. Arvind Sharma", "Interventional Cardiology", "MBBS, MD, DM (Cardiology)", 14, "+91 98450 10003", "dr.sharma@medicare.example", new BigDecimal("800.00"));
        Doctor doc2 = createDoctor("DOC-2026-0002", docUser2, genMed, "Dr. Meera Nair", "Internal Medicine", "MBBS, MD (General Medicine)", 11, "+91 98450 10004", "dr.nair@medicare.example", new BigDecimal("500.00"));
        Doctor doc3 = createDoctor("DOC-2026-0003", null, ortho, "Dr. Vikram Rao", "Orthopedic Surgery", "MBBS, MS (Orthopedics)", 16, "+91 98450 10008", "dr.rao@medicare.example", new BigDecimal("750.00"));
        Doctor doc4 = createDoctor("DOC-2026-0004", null, pedia, "Dr. Priya Menon", "Pediatrics", "MBBS, MD (Pediatrics)", 9, "+91 98450 10009", "dr.menon@medicare.example", new BigDecimal("600.00"));

        for (Doctor d : List.of(doc1, doc2, doc3, doc4)) {
            for (DayOfWeek day : List.of(DayOfWeek.MONDAY, DayOfWeek.TUESDAY, DayOfWeek.WEDNESDAY, DayOfWeek.THURSDAY, DayOfWeek.FRIDAY, DayOfWeek.SATURDAY)) {
                DoctorAvailability av = new DoctorAvailability();
                av.setDoctor(d);
                av.setDayOfWeek(day);
                av.setStartTime(LocalTime.of(9, 0));
                av.setEndTime(LocalTime.of(17, 0));
                av.setSlotDurationMinutes(30);
                av.setActive(true);
                availabilityRepository.save(av);
            }
        }

        // 7. Staff
        createStaff("STF-2026-0001", recepUser, genMed, "Kavya Deshmukh", "Senior Front-Desk Coordinator", "RECEPTIONIST", "+91 98450 10002", "reception@medicare.example", "MORNING");
        createStaff("STF-2026-0002", nurseUser, card, "Anita Joseph", "Head Ward Nurse", "NURSE", "+91 98450 10005", "nurse.anita@medicare.example", "MORNING");
        createStaff("STF-2026-0003", pharmaUser, null, "Rohan Verma", "Chief Pharmacist", "PHARMACIST", "+91 98450 10006", "pharmacy@medicare.example", "DAY");
        createStaff("STF-2026-0004", labUser, null, "Deepak Shetty", "Lead Lab Technologist", "LAB_TECH", "+91 98450 10007", "lab@medicare.example", "DAY");

        // 8. Patients
        LocalDate today = LocalDate.now();
        Patient pat1 = createPatient("PAT-2026-0001", patUser1, "Rahul Mehta", LocalDate.of(1990, 5, 14), "Male", "+91 98450 20001", "rahul.mehta@example.com", "12 MG Road, Bengaluru", "Sneha Mehta", "+91 98450 20099", "O+", "Penicillin", "Mild Hypertension", today.minusMonths(2));
        Patient pat2 = createPatient("PAT-2026-0002", null, "Ananya Iyer", LocalDate.of(1985, 11, 22), "Female", "+91 98450 20002", "ananya.iyer@example.com", "88 Koramangala 4th Block, Bengaluru", "Suresh Iyer", "+91 98450 20098", "A+", "None", "Type 2 Diabetes", today.minusMonths(1));
        Patient pat3 = createPatient("PAT-2026-0003", null, "Mohammed Farhan", LocalDate.of(1978, 3, 8), "Male", "+91 98450 20003", "farhan.m@example.com", "19 Jayanagar 3rd Block, Bengaluru", "Ayesha Farhan", "+91 98450 20097", "B+", "Sulfa drugs", "None", today.minusDays(14));
        Patient pat4 = createPatient("PAT-2026-0004", null, "Lakshmi Narayanan", LocalDate.of(1996, 8, 30), "Female", "+91 98450 20004", "lakshmi.n@example.com", "54 Whitefield Main Rd, Bengaluru", "Karthik N", "+91 98450 20096", "AB+", "None", "Asthma", today.minusDays(5));
        Patient pat5 = createPatient("PAT-2026-0005", null, "Aarav Kulkarni", LocalDate.of(2018, 2, 11), "Male", "+91 98450 20005", "kulkarni.family@example.com", "7 Malleswaram 8th Cross, Bengaluru", "Neha Kulkarni", "+91 98450 20095", "O-", "None", "None", today);

        // 9. Appointments
        Appointment apt1 = createApt("APT-2026-0001", pat1, doc1, card, today.minusDays(10), LocalTime.of(10, 0), AppointmentStatus.COMPLETED, "Routine cardiac checkup", recepUser);
        Appointment apt2 = createApt("APT-2026-0002", pat2, doc2, genMed, today.minusDays(3), LocalTime.of(11, 30), AppointmentStatus.COMPLETED, "Quarterly diabetes review", recepUser);
        Appointment apt3 = createApt("APT-2026-0003", pat1, doc1, card, today, LocalTime.of(10, 30), AppointmentStatus.CHECKED_IN, "Follow-up blood pressure monitoring", recepUser);
        Appointment apt4 = createApt("APT-2026-0004", pat3, doc3, ortho, today, LocalTime.of(11, 0), AppointmentStatus.CONFIRMED, "Right knee pain evaluation", recepUser);
        Appointment apt5 = createApt("APT-2026-0005", pat5, doc4, pedia, today.plusDays(1), LocalTime.of(14, 0), AppointmentStatus.SCHEDULED, "Annual pediatric immunization", recepUser);

        // 10. Medical Records & Vitals
        MedicalRecord mr1 = new MedicalRecord();
        mr1.setRecordCode("MR-2026-0001");
        mr1.setPatient(pat1);
        mr1.setDoctor(doc1);
        mr1.setAppointment(apt1);
        mr1.setVisitDate(LocalDateTime.now().minusDays(10));
        mr1.setChiefComplaint("Intermittent palpitations and elevated BP readings at home");
        mr1.setSymptoms("Mild dizziness, morning headache");
        mr1.setDiagnosis("Stage 1 Essential Hypertension");
        mr1.setTreatmentNotes("Low-sodium DASH diet advised. Start Amlodipine 5mg once daily.");
        mr1.setFollowUpDate(today.plusDays(14));
        mr1.setCareInstructions("Monitor BP twice weekly and avoid high-caffeine intake.");
        mr1 = medicalRecordRepository.save(mr1);

        VitalSigns vs1 = new VitalSigns();
        vs1.setPatient(pat1);
        vs1.setAppointment(apt3);
        vs1.setRecordedBy(nurseUser);
        vs1.setTemperatureCelsius(new BigDecimal("36.8"));
        vs1.setBloodPressureSystolic(134);
        vs1.setBloodPressureDiastolic(86);
        vs1.setPulseRate(76);
        vs1.setOxygenSaturation(98);
        vs1.setRespiratoryRate(16);
        vs1.setWeightKg(new BigDecimal("74.5"));
        vs1.setHeightCm(new BigDecimal("175.0"));
        vs1.setCareNotes("Patient alert, resting comfortably prior to consultation.");
        vs1.setRecordedAt(LocalDateTime.now().minusHours(1));
        vitalSignsRepository.save(vs1);

        // 11. Medicines & Batches
        Medicine med1 = createMedicine("MED-0001", "Amlodipine 5mg", "Amlodipine Besylate", "Cardiovascular", "Sun Pharma", "Tablet", 30, new BigDecimal("6.50"));
        Medicine med2 = createMedicine("MED-0002", "Metformin 500mg", "Metformin HCl", "Endocrinology", "Cipla", "Tablet", 40, new BigDecimal("4.20"));
        Medicine med3 = createMedicine("MED-0003", "Paracetamol 650mg", "Acetaminophen", "Analgesic", "GSK", "Tablet", 50, new BigDecimal("2.50"));
        Medicine med4 = createMedicine("MED-0004", "Amoxicillin 500mg", "Amoxicillin Trihydrate", "Antibiotic", "Dr. Reddy's", "Capsule", 25, new BigDecimal("12.00"));
        Medicine med5 = createMedicine("MED-0005", "Atorvastatin 20mg", "Atorvastatin Calcium", "Cardiovascular", "Lupin", "Tablet", 30, new BigDecimal("11.50"));

        MedicineBatch b1 = createBatch(med1, "AML-2601", today.plusMonths(14), 200, 180, new BigDecimal("4.20"), new BigDecimal("6.50"), "MedLine Distributors");
        createBatch(med2, "MET-2602", today.plusMonths(10), 250, 220, new BigDecimal("2.80"), new BigDecimal("4.20"), "MedLine Distributors");
        createBatch(med3, "PCM-2511", today.plusDays(25), 150, 120, new BigDecimal("1.50"), new BigDecimal("2.50"), "Apex Pharma Supply"); // Expiring soon alert!
        createBatch(med4, "AMX-2603", today.plusMonths(8), 50, 15, new BigDecimal("8.00"), new BigDecimal("12.00"), "Apex Pharma Supply"); // Low stock alert!
        createBatch(med5, "ATV-2604", today.plusMonths(18), 180, 160, new BigDecimal("7.50"), new BigDecimal("11.50"), "MedLine Distributors");

        // 12. Prescription
        Prescription rx1 = new Prescription();
        rx1.setPrescriptionCode("RX-2026-0001");
        rx1.setPatient(pat1);
        rx1.setDoctor(doc1);
        rx1.setMedicalRecord(mr1);
        rx1.setAppointment(apt1);
        rx1.setPrescriptionDate(today.minusDays(10));
        rx1.setNotes("Take consistently at the same time each morning.");
        rx1.setDispensed(true);
        PrescriptionItem rxi1 = new PrescriptionItem();
        rxi1.setPrescription(rx1);
        rxi1.setMedicine(med1);
        rxi1.setMedicineName(med1.getName());
        rxi1.setDosage("5 mg");
        rxi1.setFrequency("Once daily (OD)");
        rxi1.setDuration("30 days");
        rxi1.setQuantity(30);
        rxi1.setInstructions("After breakfast");
        rx1.getItems().add(rxi1);
        rx1 = prescriptionRepository.save(rx1);

        // Pharmacy sale
        PharmacySale sale1 = new PharmacySale();
        sale1.setSaleCode("PHM-2026-0001");
        sale1.setPatient(pat1);
        sale1.setPrescription(rx1);
        sale1.setSoldBy(pharmaUser);
        sale1.setCustomerName(pat1.getFullName());
        sale1.setSubtotal(new BigDecimal("195.00"));
        sale1.setDiscount(BigDecimal.ZERO);
        sale1.setTax(new BigDecimal("9.75"));
        sale1.setTotalAmount(new BigDecimal("204.75"));
        sale1.setPaymentMethod("UPI");
        sale1.setSaleDate(LocalDateTime.now().minusDays(10));
        PharmacySaleItem si1 = new PharmacySaleItem();
        si1.setSale(sale1);
        si1.setMedicine(med1);
        si1.setBatch(b1);
        si1.setQuantity(30);
        si1.setUnitPrice(new BigDecimal("6.50"));
        si1.setLineTotal(new BigDecimal("195.00"));
        sale1.getItems().add(si1);
        saleRepository.save(sale1);

        // 13. Lab Catalog & Tests
        LabTestCatalog cat1 = createLabCat("LAB-CBC", "Complete Blood Count (CBC)", "Hematology", "EDTA Whole Blood", "4.5 - 11.0", "10^3/uL", new BigDecimal("450.00"), 6);
        LabTestCatalog cat2 = createLabCat("LAB-LIP", "Lipid Profile", "Biochemistry", "Serum", "Total Chol < 200", "mg/dL", new BigDecimal("850.00"), 12);
        LabTestCatalog cat3 = createLabCat("LAB-HBA1C", "HbA1c (Glycated Hemoglobin)", "Endocrinology", "EDTA Blood", "4.0 - 5.6", "%", new BigDecimal("650.00"), 12);
        createLabCat("LAB-LFT", "Liver Function Test (LFT)", "Biochemistry", "Serum", "ALT 7 - 56", "U/L", new BigDecimal("900.00"), 12);

        LabTest lt1 = new LabTest();
        lt1.setRequestCode("LAB-2026-0001");
        lt1.setPatient(pat1);
        lt1.setDoctor(doc1);
        lt1.setAppointment(apt1);
        lt1.setCatalogTest(cat2);
        lt1.setTestName(cat2.getName());
        lt1.setCategory(cat2.getCategory());
        lt1.setAssignedTech(labUser);
        lt1.setStatus(LabTestStatus.COMPLETED);
        lt1.setPriority("ROUTINE");
        lt1.setSampleCollectedAt(LocalDateTime.now().minusDays(10));
        lt1.setSampleId("SMP-901");
        lt1.setClinicalNotes("Baseline lipid screening");
        lt1 = labTestRepository.save(lt1);

        LabResult lr1 = new LabResult();
        lr1.setLabTest(lt1);
        lr1.setResultValue("Total Cholesterol: 188 | LDL: 108 | HDL: 48");
        lr1.setReferenceRange("Total < 200, LDL < 130, HDL > 40");
        lr1.setUnit("mg/dL");
        lr1.setInterpretation("NORMAL");
        lr1.setRemarks("Within acceptable target range.");
        lr1.setEnteredBy(labUser);
        lr1.setCompletedAt(LocalDateTime.now().minusDays(9));
        labResultRepository.save(lr1);

        LabTest lt2 = new LabTest();
        lt2.setRequestCode("LAB-2026-0002");
        lt2.setPatient(pat2);
        lt2.setDoctor(doc2);
        lt2.setAppointment(apt2);
        lt2.setCatalogTest(cat3);
        lt2.setTestName(cat3.getName());
        lt2.setCategory(cat3.getCategory());
        lt2.setAssignedTech(labUser);
        lt2.setStatus(LabTestStatus.PROCESSING);
        lt2.setPriority("URGENT");
        lt2.setSampleCollectedAt(LocalDateTime.now().minusHours(4));
        lt2.setSampleId("SMP-902");
        labTestRepository.save(lt2);

        LabTest lt3 = new LabTest();
        lt3.setRequestCode("LAB-2026-0003");
        lt3.setPatient(pat3);
        lt3.setDoctor(doc3);
        lt3.setCatalogTest(cat1);
        lt3.setTestName(cat1.getName());
        lt3.setCategory(cat1.getCategory());
        lt3.setStatus(LabTestStatus.REQUESTED);
        lt3.setPriority("ROUTINE");
        labTestRepository.save(lt3);

        // 14. Invoices & Payments
        Invoice inv1 = new Invoice();
        inv1.setInvoiceNumber("INV-2026-0001");
        inv1.setPatient(pat1);
        inv1.setAppointment(apt1);
        inv1.setCreatedBy(recepUser);
        inv1.setIssueDate(today.minusDays(10));
        inv1.setDueDate(today.minusDays(3));
        addInvoiceItem(inv1, "CONSULTATION", "Cardiology Consultation - Dr. Arvind Sharma", 1, new BigDecimal("800.00"));
        addInvoiceItem(inv1, "LAB", "Lipid Profile Test", 1, new BigDecimal("850.00"));
        inv1.setSubtotal(new BigDecimal("1650.00"));
        inv1.setDiscountAmount(BigDecimal.ZERO);
        inv1.setTaxRate(new BigDecimal("5.00"));
        inv1.setTaxAmount(new BigDecimal("82.50"));
        inv1.setTotalAmount(new BigDecimal("1732.50"));
        inv1.setPaidAmount(new BigDecimal("1732.50"));
        inv1.setOutstandingBalance(BigDecimal.ZERO);
        inv1.setStatus(InvoiceStatus.PAID);
        inv1 = invoiceRepository.save(inv1);

        Payment pay1 = new Payment();
        pay1.setPaymentReference("PAY-2026-00001");
        pay1.setInvoice(inv1);
        pay1.setPatient(pat1);
        pay1.setReceivedBy(recepUser);
        pay1.setAmount(new BigDecimal("1732.50"));
        pay1.setPaymentMethod(PaymentMethod.CARD);
        pay1.setTransactionReference("POS-TXN-882410");
        pay1.setStatus(PaymentStatus.PAID);
        pay1.setPaidAt(LocalDateTime.now().minusDays(10));
        paymentRepository.save(pay1);

        Invoice inv2 = new Invoice();
        inv2.setInvoiceNumber("INV-2026-0002");
        inv2.setPatient(pat2);
        inv2.setAppointment(apt2);
        inv2.setCreatedBy(recepUser);
        inv2.setIssueDate(today.minusDays(3));
        inv2.setDueDate(today.plusDays(4));
        addInvoiceItem(inv2, "CONSULTATION", "Internal Medicine Consultation - Dr. Meera Nair", 1, new BigDecimal("500.00"));
        addInvoiceItem(inv2, "LAB", "HbA1c Diagnostic Panel", 1, new BigDecimal("650.00"));
        inv2.setSubtotal(new BigDecimal("1150.00"));
        inv2.setDiscountAmount(new BigDecimal("50.00"));
        inv2.setTaxRate(new BigDecimal("5.00"));
        inv2.setTaxAmount(new BigDecimal("55.00"));
        inv2.setTotalAmount(new BigDecimal("1155.00"));
        inv2.setPaidAmount(new BigDecimal("500.00"));
        inv2.setOutstandingBalance(new BigDecimal("655.00"));
        inv2.setStatus(InvoiceStatus.PARTIALLY_PAID);
        inv2 = invoiceRepository.save(inv2);

        Payment pay2 = new Payment();
        pay2.setPaymentReference("PAY-2026-00002");
        pay2.setInvoice(inv2);
        pay2.setPatient(pat2);
        pay2.setReceivedBy(recepUser);
        pay2.setAmount(new BigDecimal("500.00"));
        pay2.setPaymentMethod(PaymentMethod.UPI);
        pay2.setTransactionReference("UTR-4490128741");
        pay2.setStatus(PaymentStatus.PAID);
        pay2.setPaidAt(LocalDateTime.now().minusDays(3));
        paymentRepository.save(pay2);

        Invoice inv3 = new Invoice();
        inv3.setInvoiceNumber("INV-2026-0003");
        inv3.setPatient(pat3);
        inv3.setAppointment(apt4);
        inv3.setCreatedBy(recepUser);
        inv3.setIssueDate(today);
        inv3.setDueDate(today.plusDays(7));
        addInvoiceItem(inv3, "CONSULTATION", "Orthopedics Consultation - Dr. Vikram Rao", 1, new BigDecimal("750.00"));
        addInvoiceItem(inv3, "SERVICE", "Digital X-Ray Chest", 1, new BigDecimal("650.00"));
        inv3.setSubtotal(new BigDecimal("1400.00"));
        inv3.setDiscountAmount(BigDecimal.ZERO);
        inv3.setTaxRate(new BigDecimal("5.00"));
        inv3.setTaxAmount(new BigDecimal("70.00"));
        inv3.setTotalAmount(new BigDecimal("1470.00"));
        inv3.setPaidAmount(BigDecimal.ZERO);
        inv3.setOutstandingBalance(new BigDecimal("1470.00"));
        inv3.setStatus(InvoiceStatus.PENDING);
        invoiceRepository.save(inv3);

        // 15. Admissions (for Nurse Ward Management)
        Admission adm1 = new Admission();
        adm1.setAdmissionCode("ADM-2026-0001");
        adm1.setPatient(pat2);
        adm1.setDoctor(doc2);
        adm1.setDepartment(genMed);
        adm1.setAssignedNurse(nurseUser);
        adm1.setWardName("General Ward - East");
        adm1.setBedNumber("GW-104");
        adm1.setAdmissionDate(LocalDateTime.now().minusDays(1));
        adm1.setStatus("ADMITTED");
        adm1.setReason("Glycemic stabilization and observation");
        adm1.setCareNotes("Monitor fasting blood glucose at 07:00 AM. Ensure hydration.");
        admissionRepository.save(adm1);

        // 16. Notifications & Initial Audit Log
        Notification n1 = new Notification();
        n1.setUser(patUser1);
        n1.setTitle("Upcoming Appointment Today");
        n1.setMessage("Reminder: You are checked in for your appointment with Dr. Arvind Sharma at 10:30 AM.");
        n1.setType("APPOINTMENT");
        n1.setLinkPath("/appointments");
        notificationRepository.save(n1);

        Notification n2 = new Notification();
        n2.setUser(adminUser);
        n2.setTitle("Pharmacy Inventory Alert");
        n2.setMessage("Amoxicillin 500mg is below reorder level (15 remaining). Paracetamol batch PCM-2511 expires within 30 days.");
        n2.setType("WARNING");
        n2.setLinkPath("/pharmacy");
        notificationRepository.save(n2);

        AuditLog al = new AuditLog();
        al.setUserId(adminUser.getId());
        al.setUsername(adminUser.getUsername());
        al.setUserRole("ADMIN");
        al.setAction("SYSTEM_INITIALIZED");
        al.setEntityType("SYSTEM");
        al.setEntityId("MEDICARE-HMS");
        al.setDetails("Initialized MediCare Hospital Management System baseline data");
        auditLogRepository.save(al);
    }

    private Department createDept(String name, String code, String desc, String head, String loc, String phone) {
        Department d = new Department();
        d.setName(name);
        d.setCode(code);
        d.setDescription(desc);
        d.setHeadDoctorName(head);
        d.setLocation(loc);
        d.setPhone(phone);
        d.setActive(true);
        return departmentRepository.save(d);
    }

    private void createService(String code, String name, String cat, Department dept, BigDecimal price, String desc) {
        HospitalService s = new HospitalService();
        s.setCode(code);
        s.setName(name);
        s.setCategory(cat);
        s.setDepartment(dept);
        s.setUnitPrice(price);
        s.setDescription(desc);
        s.setActive(true);
        serviceRepository.save(s);
    }

    private User createUser(String username, String email, String rawPass, String fullName, String phone, Role role) {
        User u = new User();
        u.setUsername(username);
        u.setEmail(email);
        u.setPasswordHash(passwordEncoder.encode(rawPass));
        u.setFullName(fullName);
        u.setPhone(phone);
        u.setRole(role);
        u.setActive(true);
        return userRepository.save(u);
    }

    private Doctor createDoctor(String code, User u, Department dept, String name, String spec, String qual, int exp, String phone, String email, BigDecimal fee) {
        Doctor d = new Doctor();
        d.setDoctorCode(code);
        d.setUser(u);
        d.setDepartment(dept);
        d.setFullName(name);
        d.setSpecialization(spec);
        d.setQualification(qual);
        d.setExperienceYears(exp);
        d.setPhone(phone);
        d.setEmail(email);
        d.setConsultationFee(fee);
        d.setAvailable(true);
        return doctorRepository.save(d);
    }

    private void createStaff(String code, User u, Department dept, String name, String desig, String role, String phone, String email, String shift) {
        Staff s = new Staff();
        s.setStaffCode(code);
        s.setUser(u);
        s.setDepartment(dept);
        s.setFullName(name);
        s.setDesignation(desig);
        s.setStaffRole(role);
        s.setPhone(phone);
        s.setEmail(email);
        s.setShift(shift);
        s.setJoinDate(LocalDate.now().minusMonths(6));
        s.setActive(true);
        staffRepository.save(s);
    }

    private Patient createPatient(String code, User u, String name, LocalDate dob, String gender, String phone, String email, String addr, String ecName, String ecPhone, String blood, String allergies, String chronic, LocalDate regDate) {
        Patient p = new Patient();
        p.setPatientCode(code);
        p.setUser(u);
        p.setFullName(name);
        p.setDateOfBirth(dob);
        p.setGender(gender);
        p.setPhone(phone);
        p.setEmail(email);
        p.setAddress(addr);
        p.setEmergencyContactName(ecName);
        p.setEmergencyContactPhone(ecPhone);
        p.setBloodGroup(blood);
        p.setAllergies(allergies);
        p.setChronicConditions(chronic);
        p.setRegistrationDate(regDate);
        p.setActive(true);
        return patientRepository.save(p);
    }

    private Appointment createApt(String code, Patient p, Doctor d, Department dept, LocalDate date, LocalTime start, AppointmentStatus status, String reason, User creator) {
        Appointment a = new Appointment();
        a.setAppointmentCode(code);
        a.setPatient(p);
        a.setDoctor(d);
        a.setDepartment(dept);
        a.setAppointmentDate(date);
        a.setStartTime(start);
        a.setEndTime(start.plusMinutes(30));
        a.setStatus(status);
        a.setReason(reason);
        a.setCreatedBy(creator);
        return appointmentRepository.save(a);
    }

    private Medicine createMedicine(String code, String name, String generic, String cat, String mfg, String unit, int reorder, BigDecimal price) {
        Medicine m = new Medicine();
        m.setMedicineCode(code);
        m.setName(name);
        m.setGenericName(generic);
        m.setCategory(cat);
        m.setManufacturer(mfg);
        m.setUnit(unit);
        m.setReorderLevel(reorder);
        m.setUnitPrice(price);
        m.setActive(true);
        return medicineRepository.save(m);
    }

    private MedicineBatch createBatch(Medicine m, String batchNo, LocalDate expiry, int rec, int avail, BigDecimal pur, BigDecimal sell, String supplier) {
        MedicineBatch b = new MedicineBatch();
        b.setMedicine(m);
        b.setBatchNumber(batchNo);
        b.setExpiryDate(expiry);
        b.setQuantityReceived(rec);
        b.setQuantityAvailable(avail);
        b.setPurchasePrice(pur);
        b.setSellingPrice(sell);
        b.setSupplierName(supplier);
        b.setPurchaseDate(LocalDate.now().minusMonths(1));
        return batchRepository.save(b);
    }

    private LabTestCatalog createLabCat(String code, String name, String cat, String sample, String range, String unit, BigDecimal fee, int tat) {
        LabTestCatalog c = new LabTestCatalog();
        c.setTestCode(code);
        c.setName(name);
        c.setCategory(cat);
        c.setSampleType(sample);
        c.setNormalRange(range);
        c.setUnit(unit);
        c.setFee(fee);
        c.setTurnaroundHours(tat);
        c.setActive(true);
        return labCatalogRepository.save(c);
    }

    private void addInvoiceItem(Invoice inv, String type, String desc, int qty, BigDecimal price) {
        InvoiceItem it = new InvoiceItem();
        it.setInvoice(inv);
        it.setItemType(type);
        it.setDescription(desc);
        it.setQuantity(qty);
        it.setUnitPrice(price);
        it.setLineTotal(price.multiply(BigDecimal.valueOf(qty)));
        inv.getItems().add(it);
    }
}

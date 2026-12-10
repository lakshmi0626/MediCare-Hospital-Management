package com.medicare.service;

import com.medicare.dto.ClinicalDtos.*;
import com.medicare.entity.*;
import com.medicare.exception.BadRequestException;
import com.medicare.exception.ConflictException;
import com.medicare.exception.ForbiddenException;
import com.medicare.exception.ResourceNotFoundException;
import com.medicare.repository.*;
import com.medicare.security.UserPrincipal;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;

@Service
public class ClinicalService {
    private final MedicalRecordRepository medicalRecordRepository;
    private final VitalSignsRepository vitalSignsRepository;
    private final PrescriptionRepository prescriptionRepository;
    private final AdmissionRepository admissionRepository;
    private final PatientRepository patientRepository;
    private final DoctorRepository doctorRepository;
    private final AppointmentRepository appointmentRepository;
    private final DepartmentRepository departmentRepository;
    private final MedicineRepository medicineRepository;
    private final UserRepository userRepository;
    private final NotificationService notificationService;
    private final AuditService auditService;

    public ClinicalService(
            MedicalRecordRepository medicalRecordRepository,
            VitalSignsRepository vitalSignsRepository,
            PrescriptionRepository prescriptionRepository,
            AdmissionRepository admissionRepository,
            PatientRepository patientRepository,
            DoctorRepository doctorRepository,
            AppointmentRepository appointmentRepository,
            DepartmentRepository departmentRepository,
            MedicineRepository medicineRepository,
            UserRepository userRepository,
            NotificationService notificationService,
            AuditService auditService) {
        this.medicalRecordRepository = medicalRecordRepository;
        this.vitalSignsRepository = vitalSignsRepository;
        this.prescriptionRepository = prescriptionRepository;
        this.admissionRepository = admissionRepository;
        this.patientRepository = patientRepository;
        this.doctorRepository = doctorRepository;
        this.appointmentRepository = appointmentRepository;
        this.departmentRepository = departmentRepository;
        this.medicineRepository = medicineRepository;
        this.userRepository = userRepository;
        this.notificationService = notificationService;
        this.auditService = auditService;
    }

    public List<MedicalRecordDto> getPatientMedicalRecords(Long patientId, UserPrincipal principal) {
        Patient p = patientRepository.findById(patientId)
                .orElseThrow(() -> new ResourceNotFoundException("Patient not found"));
        enforcePatientAccess(p, principal);
        return medicalRecordRepository.findByPatientIdOrderByVisitDateDesc(patientId)
                .stream().map(this::toMedicalRecordDto).toList();
    }

    public List<MedicalRecordDto> listAllMedicalRecords(UserPrincipal principal) {
        if (principal.getRoleName() == RoleName.PATIENT) {
            Patient p = patientRepository.findByUserId(principal.getId())
                    .orElseThrow(() -> new ResourceNotFoundException("Patient profile not found"));
            return getPatientMedicalRecords(p.getId(), principal);
        }
        if (principal.getRoleName() == RoleName.DOCTOR) {
            Doctor doc = doctorRepository.findByUserId(principal.getId()).orElse(null);
            if (doc != null) {
                return medicalRecordRepository.findByDoctorIdOrderByVisitDateDesc(doc.getId())
                        .stream().map(this::toMedicalRecordDto).toList();
            }
        }
        return medicalRecordRepository.findAll().stream().map(this::toMedicalRecordDto).toList();
    }

    @Transactional
    public MedicalRecordDto createMedicalRecord(MedicalRecordRequest req, UserPrincipal principal) {
        if (req == null) throw new BadRequestException("Medical record request is required");
        if (req.patientId() == null || req.diagnosis() == null || req.diagnosis().isBlank()) {
            throw new BadRequestException("Patient and diagnosis are required");
        }
        Patient patient = patientRepository.findById(req.patientId())
                .orElseThrow(() -> new ResourceNotFoundException("Patient not found"));
        Doctor doctor = resolveDoctor(req.doctorId(), principal);

        MedicalRecord mr = new MedicalRecord();
        mr.setRecordCode(generateRecordCode());
        mr.setPatient(patient);
        mr.setDoctor(doctor);
        if (req.appointmentId() != null) {
            Appointment apt = appointmentRepository.findById(req.appointmentId())
                    .orElseThrow(() -> new ResourceNotFoundException("Appointment not found"));
            mr.setAppointment(apt);
            if (apt.getStatus() != AppointmentStatus.COMPLETED) {
                apt.setStatus(AppointmentStatus.COMPLETED);
                appointmentRepository.save(apt);
            }
        }
        mr.setVisitDate(LocalDateTime.now());
        mr.setChiefComplaint(req.chiefComplaint());
        mr.setSymptoms(req.symptoms());
        mr.setDiagnosis(req.diagnosis().trim());
        mr.setTreatmentNotes(req.treatmentNotes());
        mr.setFollowUpDate(req.followUpDate());
        mr.setCareInstructions(req.careInstructions());
        mr = medicalRecordRepository.save(mr);

        auditService.log("CREATE_MEDICAL_RECORD", "MEDICAL_RECORD", mr.getRecordCode(),
                "Recorded consultation diagnosis for " + patient.getPatientCode());
        return toMedicalRecordDto(mr);
    }

    public List<VitalSignsDto> getPatientVitals(Long patientId, UserPrincipal principal) {
        Patient p = patientRepository.findById(patientId)
                .orElseThrow(() -> new ResourceNotFoundException("Patient not found"));
        enforcePatientAccess(p, principal);
        return vitalSignsRepository.findByPatientIdOrderByRecordedAtDesc(patientId)
                .stream().map(this::toVitalSignsDto).toList();
    }

    @Transactional
    public VitalSignsDto recordVitals(VitalSignsRequest req, UserPrincipal principal) {
        if (req == null || req.patientId() == null) throw new BadRequestException("Vitals request and patient ID are required");
        Patient p = patientRepository.findById(req.patientId())
                .orElseThrow(() -> new ResourceNotFoundException("Patient not found"));
        VitalSigns v = new VitalSigns();
        v.setPatient(p);
        if (req.appointmentId() != null) {
            v.setAppointment(appointmentRepository.findById(req.appointmentId()).orElse(null));
        }
        if (principal != null) {
            userRepository.findById(principal.getId()).ifPresent(v::setRecordedBy);
        }
        v.setTemperatureCelsius(req.temperatureCelsius());
        v.setBloodPressureSystolic(req.bloodPressureSystolic());
        v.setBloodPressureDiastolic(req.bloodPressureDiastolic());
        v.setPulseRate(req.pulseRate());
        v.setOxygenSaturation(req.oxygenSaturation());
        v.setRespiratoryRate(req.respiratoryRate());
        v.setWeightKg(req.weightKg());
        v.setHeightCm(req.heightCm());
        v.setCareNotes(req.careNotes());
        v.setRecordedAt(LocalDateTime.now());
        v = vitalSignsRepository.save(v);

        auditService.log("RECORD_VITAL_SIGNS", "VITAL_SIGNS", v.getId().toString(),
                "Recorded vitals for " + p.getPatientCode());
        return toVitalSignsDto(v);
    }

    public List<PrescriptionDto> listPrescriptions(Long patientId, UserPrincipal principal) {
        if (principal != null && principal.getRoleName() == RoleName.PATIENT) {
            Patient p = patientRepository.findByUserId(principal.getId())
                    .orElseThrow(() -> new ResourceNotFoundException("Patient profile not found"));
            return prescriptionRepository.findByPatientIdOrderByPrescriptionDateDescIdDesc(p.getId())
                    .stream().map(this::toPrescriptionDto).toList();
        }
        if (patientId != null) {
            return prescriptionRepository.findByPatientIdOrderByPrescriptionDateDescIdDesc(patientId)
                    .stream().map(this::toPrescriptionDto).toList();
        }
        return prescriptionRepository.findAllByOrderByCreatedAtDesc()
                .stream().map(this::toPrescriptionDto).toList();
    }

    public PrescriptionDto getPrescription(Long id, UserPrincipal principal) {
        Prescription rx = prescriptionRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Prescription not found"));
        enforcePatientAccess(rx.getPatient(), principal);
        return toPrescriptionDto(rx);
    }

    @Transactional
    public PrescriptionDto createPrescription(PrescriptionRequest req, UserPrincipal principal) {
        if (req == null) throw new BadRequestException("Prescription request is required");
        validateRequiredId(req.patientId(), "Patient ID");
        validateOptionalId(req.doctorId(), "Doctor ID");
        validateOptionalId(req.medicalRecordId(), "Medical record ID");
        validateOptionalId(req.appointmentId(), "Appointment ID");
        if (req.items() == null || req.items().isEmpty()) {
            throw new BadRequestException("Prescription must contain at least one medicine item");
        }
        Patient patient = patientRepository.findById(req.patientId())
                .orElseThrow(() -> new ResourceNotFoundException("Patient not found"));
        Doctor doctor = resolveDoctor(req.doctorId(), principal);

        Prescription rx = new Prescription();
        rx.setPrescriptionCode(generatePrescriptionCode());
        rx.setPatient(patient);
        rx.setDoctor(doctor);
        rx.setPrescriptionDate(LocalDate.now());
        rx.setNotes(req.notes());
        if (req.medicalRecordId() != null) {
            rx.setMedicalRecord(medicalRecordRepository.findById(req.medicalRecordId()).orElse(null));
        }
        if (req.appointmentId() != null) {
            rx.setAppointment(appointmentRepository.findById(req.appointmentId()).orElse(null));
        }

        for (PrescriptionItemRequest itemReq : req.items()) {
            if (itemReq == null) {
                throw new BadRequestException("Prescription items cannot be null");
            }
            if (itemReq.dosage() == null || itemReq.dosage().isBlank()
                    || itemReq.frequency() == null || itemReq.frequency().isBlank()
                    || itemReq.duration() == null || itemReq.duration().isBlank()) {
                throw new BadRequestException("Prescription item dosage, frequency, and duration are required");
            }
            validateOptionalId(itemReq.medicineId(), "Medicine ID");
            if (itemReq.quantity() <= 0) {
                throw new BadRequestException("Prescription item quantity must be positive");
            }
            PrescriptionItem item = new PrescriptionItem();
            item.setPrescription(rx);
            if (itemReq.medicineId() != null) {
                Medicine med = medicineRepository.findById(itemReq.medicineId())
                        .orElseThrow(() -> new ResourceNotFoundException("Medicine not found"));
                item.setMedicine(med);
                item.setMedicineName(med.getName());
            } else {
                if (itemReq.medicineName() == null || itemReq.medicineName().isBlank()) {
                    throw new BadRequestException("Medicine ID or medicine name is required");
                }
                item.setMedicineName(itemReq.medicineName().trim());
            }
            item.setDosage(itemReq.dosage().trim());
            item.setFrequency(itemReq.frequency().trim());
            item.setDuration(itemReq.duration().trim());
            item.setQuantity(itemReq.quantity());
            item.setInstructions(itemReq.instructions());
            rx.getItems().add(item);
        }

        rx = prescriptionRepository.save(rx);
        notificationService.notifyUser(patient.getUser(),
                "New Prescription Issued",
                "Dr. " + doctor.getFullName() + " issued prescription " + rx.getPrescriptionCode() + ".",
                "PRESCRIPTION", "/prescriptions");
        auditService.log("CREATE_PRESCRIPTION", "PRESCRIPTION", rx.getPrescriptionCode(),
                "Issued prescription for " + patient.getPatientCode());
        return toPrescriptionDto(rx);
    }

    public List<AdmissionDto> listAdmissions(String status) {
        List<Admission> list = (status != null && !status.isBlank())
                ? admissionRepository.findByStatusOrderByAdmissionDateDesc(status.trim().toUpperCase())
                : admissionRepository.findAllByOrderByAdmissionDateDesc();
        return list.stream().map(this::toAdmissionDto).toList();
    }

    @Transactional
    public AdmissionDto createAdmission(AdmissionRequest req) {
        if (req == null) throw new BadRequestException("Admission request is required");
        if (req.patientId() == null || req.patientId() <= 0 || req.wardName() == null || req.wardName().isBlank()
                || req.bedNumber() == null || req.bedNumber().isBlank()) {
            throw new BadRequestException("A valid patient ID, ward, and bed are required");
        }
        validateOptionalId(req.doctorId(), "Doctor ID");
        validateOptionalId(req.departmentId(), "Department ID");
        validateOptionalId(req.assignedNurseUserId(), "Assigned nurse user ID");
        Patient patient = patientRepository.findById(req.patientId())
                .orElseThrow(() -> new ResourceNotFoundException("Patient not found"));
        String ward = req.wardName().trim();
        String bed = req.bedNumber().trim();
        if (admissionRepository.existsByWardNameIgnoreCaseAndBedNumberIgnoreCaseAndStatus(ward, bed, "ADMITTED")) {
            throw new ConflictException("Bed " + bed + " in ward " + ward + " is currently occupied");
        }
        Admission adm = new Admission();
        adm.setAdmissionCode(generateAdmissionCode());
        adm.setPatient(patient);
        if (req.doctorId() != null) {
            adm.setDoctor(doctorRepository.findById(req.doctorId()).orElse(null));
        }
        if (req.departmentId() != null) {
            adm.setDepartment(departmentRepository.findById(req.departmentId()).orElse(null));
        }
        if (req.assignedNurseUserId() != null) {
            adm.setAssignedNurse(userRepository.findById(req.assignedNurseUserId()).orElse(null));
        }
        adm.setWardName(ward);
        adm.setBedNumber(bed);
        adm.setReason(req.reason());
        adm.setCareNotes(req.careNotes());
        adm.setStatus("ADMITTED");
        adm = admissionRepository.save(adm);

        auditService.log("ADMIT_PATIENT", "ADMISSION", adm.getAdmissionCode(),
                "Admitted " + patient.getPatientCode() + " to " + adm.getWardName() + " / " + adm.getBedNumber());
        return toAdmissionDto(adm);
    }

    private static final Set<String> VALID_ADMISSION_STATUSES = Set.of("ADMITTED", "DISCHARGED", "TRANSFERRED");

    @Transactional
    public AdmissionDto updateCareNotes(Long admissionId, String careNotes, String status) {
        Admission adm = admissionRepository.findById(admissionId)
                .orElseThrow(() -> new ResourceNotFoundException("Admission not found"));
        if (careNotes != null) adm.setCareNotes(careNotes);
        if (status != null && !status.isBlank()) {
            String normalizedStatus = status.trim().toUpperCase();
            if (!VALID_ADMISSION_STATUSES.contains(normalizedStatus)) {
                throw new BadRequestException("Invalid admission status: " + status);
            }
            String currentStatus = adm.getStatus() != null ? adm.getStatus().trim().toUpperCase() : "";
            if (("DISCHARGED".equals(currentStatus) || "TRANSFERRED".equals(currentStatus))
                    && !currentStatus.equals(normalizedStatus)) {
                throw new BadRequestException("Cannot reopen or change a terminal " + currentStatus.toLowerCase() + " admission");
            }
            adm.setStatus(normalizedStatus);
            if ("DISCHARGED".equals(normalizedStatus) && adm.getDischargeDate() == null) {
                adm.setDischargeDate(LocalDateTime.now());
            }
        }
        adm = admissionRepository.save(adm);
        auditService.log("UPDATE_ADMISSION", "ADMISSION", adm.getAdmissionCode(), "Updated nurse care notes / status " + adm.getStatus());
        return toAdmissionDto(adm);
    }

    private String generateRecordCode() {
        int year = LocalDate.now().getYear();
        long seq = medicalRecordRepository.count() + 1;
        String code;
        do {
            code = String.format("MR-%d-%04d", year, seq++);
        } while (medicalRecordRepository.existsByRecordCode(code));
        return code;
    }

    private String generatePrescriptionCode() {
        int year = LocalDate.now().getYear();
        long seq = prescriptionRepository.count() + 1;
        String code;
        do {
            code = String.format("RX-%d-%04d", year, seq++);
        } while (prescriptionRepository.existsByPrescriptionCode(code));
        return code;
    }

    private String generateAdmissionCode() {
        int year = LocalDate.now().getYear();
        long seq = admissionRepository.count() + 1;
        String code;
        do {
            code = String.format("ADM-%d-%04d", year, seq++);
        } while (admissionRepository.existsByAdmissionCode(code));
        return code;
    }

    private Doctor resolveDoctor(Long doctorId, UserPrincipal principal) {
        if (doctorId != null) {
            return doctorRepository.findById(doctorId)
                    .orElseThrow(() -> new ResourceNotFoundException("Doctor not found"));
        }
        if (principal != null && principal.getRoleName() == RoleName.DOCTOR) {
            return doctorRepository.findByUserId(principal.getId())
                    .orElseThrow(() -> new ResourceNotFoundException("Doctor profile not linked to user"));
        }
        throw new BadRequestException("Doctor ID is required");
    }

    private void enforcePatientAccess(Patient patient, UserPrincipal principal) {
        if (principal != null && principal.getRoleName() == RoleName.PATIENT) {
            if (patient.getUser() == null || !patient.getUser().getId().equals(principal.getId())) {
                throw new ForbiddenException("Patients may only access their own clinical records");
            }
        }
    }

    private MedicalRecordDto toMedicalRecordDto(MedicalRecord mr) {
        return new MedicalRecordDto(
                mr.getId(), mr.getRecordCode(),
                mr.getPatient().getId(), mr.getPatient().getFullName(), mr.getPatient().getPatientCode(),
                mr.getDoctor().getId(), mr.getDoctor().getFullName(),
                mr.getAppointment() != null ? mr.getAppointment().getId() : null,
                mr.getVisitDate(), mr.getChiefComplaint(), mr.getSymptoms(), mr.getDiagnosis(),
                mr.getTreatmentNotes(), mr.getFollowUpDate(), mr.getCareInstructions()
        );
    }

    private VitalSignsDto toVitalSignsDto(VitalSigns v) {
        return new VitalSignsDto(
                v.getId(), v.getPatient().getId(), v.getPatient().getFullName(),
                v.getAppointment() != null ? v.getAppointment().getId() : null,
                v.getRecordedBy() != null ? v.getRecordedBy().getFullName() : "Clinical Staff",
                v.getTemperatureCelsius(), v.getBloodPressureSystolic(), v.getBloodPressureDiastolic(),
                v.getPulseRate(), v.getOxygenSaturation(), v.getRespiratoryRate(),
                v.getWeightKg(), v.getHeightCm(), v.getCareNotes(), v.getRecordedAt()
        );
    }

    private void validateRequiredId(Long id, String fieldName) {
        if (id == null || id <= 0) throw new BadRequestException(fieldName + " must be a positive integer");
    }

    private void validateOptionalId(Long id, String fieldName) {
        if (id != null && id <= 0) throw new BadRequestException(fieldName + " must be a positive integer");
    }

    public PrescriptionDto toPrescriptionDto(Prescription rx) {
        List<PrescriptionItemDto> items = rx.getItems().stream()
                .map(i -> new PrescriptionItemDto(
                        i.getId(),
                        i.getMedicine() != null ? i.getMedicine().getId() : null,
                        i.getMedicineName(), i.getDosage(), i.getFrequency(),
                        i.getDuration(), i.getQuantity(), i.getInstructions()))
                .toList();
        return new PrescriptionDto(
                rx.getId(), rx.getPrescriptionCode(),
                rx.getPatient().getId(), rx.getPatient().getPatientCode(), rx.getPatient().getFullName(),
                rx.getDoctor().getId(), rx.getDoctor().getFullName(), rx.getDoctor().getSpecialization(),
                rx.getAppointment() != null ? rx.getAppointment().getId() : null,
                rx.getPrescriptionDate(), rx.getNotes(), rx.isDispensed(), items
        );
    }

    private AdmissionDto toAdmissionDto(Admission a) {
        return new AdmissionDto(
                a.getId(), a.getAdmissionCode(),
                a.getPatient().getId(), a.getPatient().getPatientCode(), a.getPatient().getFullName(),
                a.getDoctor() != null ? a.getDoctor().getId() : null,
                a.getDoctor() != null ? a.getDoctor().getFullName() : null,
                a.getDepartment() != null ? a.getDepartment().getId() : null,
                a.getDepartment() != null ? a.getDepartment().getName() : null,
                a.getAssignedNurse() != null ? a.getAssignedNurse().getId() : null,
                a.getAssignedNurse() != null ? a.getAssignedNurse().getFullName() : null,
                a.getWardName(), a.getBedNumber(), a.getAdmissionDate(), a.getDischargeDate(),
                a.getStatus(), a.getReason(), a.getCareNotes()
        );
    }
}

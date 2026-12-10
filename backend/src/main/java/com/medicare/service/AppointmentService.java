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
import java.time.LocalTime;
import java.util.List;

@Service
public class AppointmentService {
    private final AppointmentRepository appointmentRepository;
    private final PatientRepository patientRepository;
    private final DoctorRepository doctorRepository;
    private final DepartmentRepository departmentRepository;
    private final UserRepository userRepository;
    private final NotificationService notificationService;
    private final AuditService auditService;

    public AppointmentService(
            AppointmentRepository appointmentRepository,
            PatientRepository patientRepository,
            DoctorRepository doctorRepository,
            DepartmentRepository departmentRepository,
            UserRepository userRepository,
            NotificationService notificationService,
            AuditService auditService) {
        this.appointmentRepository = appointmentRepository;
        this.patientRepository = patientRepository;
        this.doctorRepository = doctorRepository;
        this.departmentRepository = departmentRepository;
        this.userRepository = userRepository;
        this.notificationService = notificationService;
        this.auditService = auditService;
    }

    public List<AppointmentDto> listAppointments(LocalDate date, Long doctorId, Long patientId, String statusStr, String search, UserPrincipal principal) {
        Long scopedPatientId = patientId;
        Long scopedDoctorId = doctorId;

        if (principal != null) {
            if (principal.getRoleName() == RoleName.PATIENT) {
                Patient p = patientRepository.findByUserId(principal.getId())
                        .orElseThrow(() -> new ResourceNotFoundException("Patient profile not found"));
                scopedPatientId = p.getId();
            } else if (principal.getRoleName() == RoleName.DOCTOR) {
                // Never trust a doctor-supplied doctorId filter: always scope results to
                // the authenticated doctor's own profile.
                scopedDoctorId = doctorRepository.findByUserId(principal.getId())
                        .map(Doctor::getId)
                        .orElseThrow(() -> new ResourceNotFoundException("Doctor profile not found"));
            }
        }

        AppointmentStatus status = null;
        if (statusStr != null && !statusStr.isBlank()) {
            try {
                status = AppointmentStatus.valueOf(statusStr.trim().toUpperCase());
            } catch (IllegalArgumentException e) {
                throw new BadRequestException("Invalid appointment status: " + statusStr);
            }
        }

        return appointmentRepository.filterAppointments(date, scopedDoctorId, scopedPatientId, status, search)
                .stream()
                .map(this::toDto)
                .toList();
    }

    public AppointmentDto getAppointment(Long id, UserPrincipal principal) {
        validateAppointmentId(id);
        Appointment a = appointmentRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Appointment not found"));
        enforceReadAccess(a, principal);
        return toDto(a);
    }

    @Transactional
    public AppointmentDto bookAppointment(AppointmentRequest req, UserPrincipal principal) {
        if (req == null) throw new BadRequestException("Appointment request is required");
        if (req.patientId() == null || req.doctorId() == null || req.appointmentDate() == null || req.startTime() == null) {
            throw new BadRequestException("Patient, doctor, appointment date, and start time are required");
        }
        validatePositiveId(req.patientId(), "Patient ID");
        validatePositiveId(req.doctorId(), "Doctor ID");
        validateOptionalPositiveId(req.departmentId(), "Department ID");
        validateAppointmentText(req.reason(), "reason");
        validateAppointmentText(req.notes(), "notes");
        Patient patient = patientRepository.findById(req.patientId())
                .orElseThrow(() -> new ResourceNotFoundException("Patient not found"));
        if (principal != null && principal.getRoleName() == RoleName.PATIENT) {
            if (patient.getUser() == null || !patient.getUser().getId().equals(principal.getId())) {
                throw new ForbiddenException("Patients may only book appointments for themselves");
            }
        }

        Doctor doctor = doctorRepository.findById(req.doctorId())
                .orElseThrow(() -> new ResourceNotFoundException("Doctor not found"));
        if (!doctor.isAvailable()) {
            throw new BadRequestException("Selected doctor is currently unavailable");
        }

        Department dept = req.departmentId() != null
                ? departmentRepository.findById(req.departmentId())
                        .orElseThrow(() -> new ResourceNotFoundException("Department not found"))
                : doctor.getDepartment();

        if (req.appointmentDate().isBefore(LocalDate.now())) {
            throw new BadRequestException("Appointment date cannot be in the past");
        }
        if (req.appointmentDate().isEqual(LocalDate.now()) && req.startTime().isBefore(LocalTime.now())) {
            throw new BadRequestException("Appointment time cannot be in the past");
        }
        LocalTime endTime = req.endTime() != null ? req.endTime() : req.startTime().plusMinutes(30);
        if (!endTime.isAfter(req.startTime())) {
            throw new BadRequestException("End time must be after start time");
        }

        // Pessimistic lock check to prevent concurrent double booking
        List<Appointment> conflicts = appointmentRepository.findConflictingActiveAppointments(
                doctor.getId(), req.appointmentDate(), req.startTime(), endTime);
        if (!conflicts.isEmpty()) {
            throw new ConflictException("This time slot is already booked for " + doctor.getFullName());
        }

        Appointment a = new Appointment();
        a.setAppointmentCode(generateAppointmentCode());
        a.setPatient(patient);
        a.setDoctor(doctor);
        a.setDepartment(dept);
        a.setAppointmentDate(req.appointmentDate());
        a.setStartTime(req.startTime());
        a.setEndTime(endTime);
        a.setStatus(AppointmentStatus.SCHEDULED);
        a.setReason(req.reason());
        a.setNotes(req.notes());
        if (principal != null) {
            userRepository.findById(principal.getId()).ifPresent(a::setCreatedBy);
        }

        a = appointmentRepository.save(a);

        notificationService.notifyUser(patient.getUser(),
                "Appointment Scheduled",
                "Your appointment " + a.getAppointmentCode() + " with " + doctor.getFullName() + " on " + a.getAppointmentDate() + " at " + a.getStartTime() + " is scheduled.",
                "APPOINTMENT", "/appointments");
        notificationService.notifyUser(doctor.getUser(),
                "New Appointment Booked",
                "Patient " + patient.getFullName() + " booked " + a.getAppointmentDate() + " at " + a.getStartTime() + ".",
                "APPOINTMENT", "/appointments");

        auditService.log("BOOK_APPOINTMENT", "APPOINTMENT", a.getAppointmentCode(),
                "Booked " + patient.getPatientCode() + " with " + doctor.getDoctorCode() + " at " + a.getAppointmentDate() + " " + a.getStartTime());
        return toDto(a);
    }

    @Transactional
    public AppointmentDto rescheduleAppointment(Long id, RescheduleRequest req, UserPrincipal principal) {
        validateAppointmentId(id);
        if (req == null || req.appointmentDate() == null || req.startTime() == null) {
            throw new BadRequestException("Reschedule request, appointment date, and start time are required");
        }
        Appointment a = appointmentRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Appointment not found"));
        enforceWriteAccess(a, principal);
        if (a.getStatus() == AppointmentStatus.COMPLETED
                || a.getStatus() == AppointmentStatus.CANCELLED
                || a.getStatus() == AppointmentStatus.NO_SHOW) {
            throw new BadRequestException("Cannot reschedule a completed, cancelled, or no-show appointment");
        }
        if (req.appointmentDate().isBefore(LocalDate.now())) {
            throw new BadRequestException("Rescheduled appointment date cannot be in the past");
        }
        if (req.appointmentDate().isEqual(LocalDate.now()) && req.startTime().isBefore(LocalTime.now())) {
            throw new BadRequestException("Rescheduled appointment time cannot be in the past");
        }

        LocalTime endTime = req.endTime() != null ? req.endTime() : req.startTime().plusMinutes(30);
        if (!endTime.isAfter(req.startTime())) {
            throw new BadRequestException("End time must be after start time");
        }
        List<Appointment> conflicts = appointmentRepository.findConflictingActiveAppointments(
                a.getDoctor().getId(), req.appointmentDate(), req.startTime(), endTime);
        final Long appointmentId = a.getId();
        boolean hasOtherConflict = conflicts.stream().anyMatch(c -> !c.getId().equals(appointmentId));
        if (hasOtherConflict) {
            throw new ConflictException("Target time slot is already booked for this doctor");
        }

        a.setAppointmentDate(req.appointmentDate());
        a.setStartTime(req.startTime());
        a.setEndTime(endTime);
        if (req.notes() != null) a.setNotes(req.notes());
        a.setStatus(AppointmentStatus.SCHEDULED);
        a = appointmentRepository.save(a);

        notificationService.notifyUser(a.getPatient().getUser(),
                "Appointment Rescheduled",
                "Appointment " + a.getAppointmentCode() + " moved to " + a.getAppointmentDate() + " at " + a.getStartTime() + ".",
                "APPOINTMENT", "/appointments");
        auditService.log("RESCHEDULE_APPOINTMENT", "APPOINTMENT", a.getAppointmentCode(),
                "Rescheduled to " + req.appointmentDate() + " " + req.startTime());
        return toDto(a);
    }

    @Transactional
    public AppointmentDto updateStatus(Long id, String statusStr, UserPrincipal principal) {
        validateAppointmentId(id);
        Appointment a = appointmentRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Appointment not found"));

        if (statusStr == null || statusStr.isBlank()) {
            throw new BadRequestException("Appointment status is required");
        }

        AppointmentStatus next;
        try {
            next = AppointmentStatus.valueOf(statusStr.trim().toUpperCase());
        } catch (IllegalArgumentException e) {
            throw new BadRequestException("Invalid appointment status: " + statusStr);
        }

        if (principal != null && principal.getRoleName() == RoleName.PATIENT) {
            enforceReadAccess(a, principal);
            if (next != AppointmentStatus.CANCELLED) {
                throw new ForbiddenException("Patients may only cancel their own appointments");
            }
        }

        if ((a.getStatus() == AppointmentStatus.COMPLETED
                || a.getStatus() == AppointmentStatus.CANCELLED
                || a.getStatus() == AppointmentStatus.NO_SHOW)
                && a.getStatus() != next) {
            throw new BadRequestException("Cannot change status of a " + a.getStatus().name().toLowerCase() + " appointment");
        }

        a.setStatus(next);
        a = appointmentRepository.save(a);
        notificationService.notifyUser(a.getPatient().getUser(),
                "Appointment Status Updated",
                "Appointment " + a.getAppointmentCode() + " is now " + next.name().replace('_', ' '),
                "APPOINTMENT", "/appointments");
        auditService.log("UPDATE_APPOINTMENT_STATUS", "APPOINTMENT", a.getAppointmentCode(), "Status -> " + next.name());
        return toDto(a);
    }

    @Transactional
    public AppointmentDto sendReminder(Long id) {
        validateAppointmentId(id);
        Appointment a = appointmentRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Appointment not found"));
        if (a.getStatus() == AppointmentStatus.CANCELLED || a.getStatus() == AppointmentStatus.COMPLETED || a.getStatus() == AppointmentStatus.NO_SHOW) {
            throw new BadRequestException("Cannot send reminder for a closed or cancelled appointment");
        }
        a.setReminderSent(true);
        a = appointmentRepository.save(a);
        notificationService.notifyUser(a.getPatient().getUser(),
                "Appointment Reminder",
                "Reminder: You have an appointment with " + a.getDoctor().getFullName() + " on " + a.getAppointmentDate() + " at " + a.getStartTime() + ".",
                "REMINDER", "/appointments");
        auditService.log("SEND_APPOINTMENT_REMINDER", "APPOINTMENT", a.getAppointmentCode(), "Dispatched in-portal reminder");
        return toDto(a);
    }

    private void validatePositiveId(Long id, String fieldName) {
        if (id == null || id <= 0) throw new BadRequestException(fieldName + " must be a positive integer");
    }

    private void validateOptionalPositiveId(Long id, String fieldName) {
        if (id != null && id <= 0) throw new BadRequestException(fieldName + " must be a positive integer");
    }

    private void validateAppointmentId(Long id) {
        if (id == null || id <= 0) {
            throw new BadRequestException("Appointment ID must be a positive integer");
        }
    }

    private void validateAppointmentText(String value, String fieldName) {
        if (value != null && value.length() > 2000) {
            throw new BadRequestException("Appointment " + fieldName + " must not exceed 2000 characters");
        }
    }

    private String generateAppointmentCode() {
        int year = LocalDate.now().getYear();
        long seq = appointmentRepository.count() + 1;
        String code;
        do {
            code = String.format("APT-%d-%04d", year, seq++);
        } while (appointmentRepository.existsByAppointmentCode(code));
        return code;
    }

    private void enforceReadAccess(Appointment a, UserPrincipal principal) {
        if (principal != null && principal.getRoleName() == RoleName.PATIENT) {
            if (a.getPatient().getUser() == null || !a.getPatient().getUser().getId().equals(principal.getId())) {
                throw new ForbiddenException("Patients may only access their own appointments");
            }
        }
    }

    private void enforceWriteAccess(Appointment a, UserPrincipal principal) {
        if (principal != null && principal.getRoleName() == RoleName.PATIENT) {
            if (a.getPatient().getUser() == null || !a.getPatient().getUser().getId().equals(principal.getId())) {
                throw new ForbiddenException("Patients may only modify their own appointments");
            }
        }
    }

    public AppointmentDto toDto(Appointment a) {
        return new AppointmentDto(
                a.getId(), a.getAppointmentCode(),
                a.getPatient().getId(), a.getPatient().getPatientCode(), a.getPatient().getFullName(), a.getPatient().getPhone(),
                a.getDoctor().getId(), a.getDoctor().getDoctorCode(), a.getDoctor().getFullName(), a.getDoctor().getSpecialization(),
                a.getDepartment().getId(), a.getDepartment().getName(),
                a.getAppointmentDate(), a.getStartTime(), a.getEndTime(),
                a.getStatus().name(), a.getReason(), a.getNotes(), a.isReminderSent(), a.getDoctor().getConsultationFee()
        );
    }
}

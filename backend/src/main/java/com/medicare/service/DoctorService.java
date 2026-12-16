package com.medicare.service;

import com.medicare.dto.ClinicalDtos.*;
import com.medicare.entity.*;
import com.medicare.exception.BadRequestException;
import com.medicare.exception.ConflictException;
import com.medicare.exception.ResourceNotFoundException;
import com.medicare.repository.*;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

@Service
public class DoctorService {
    private final DoctorRepository doctorRepository;
    private final DoctorAvailabilityRepository availabilityRepository;
    private final DepartmentRepository departmentRepository;
    private final AppointmentRepository appointmentRepository;
    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuditService auditService;

    public DoctorService(
            DoctorRepository doctorRepository,
            DoctorAvailabilityRepository availabilityRepository,
            DepartmentRepository departmentRepository,
            AppointmentRepository appointmentRepository,
            UserRepository userRepository,
            RoleRepository roleRepository,
            PasswordEncoder passwordEncoder,
            AuditService auditService) {
        this.doctorRepository = doctorRepository;
        this.availabilityRepository = availabilityRepository;
        this.departmentRepository = departmentRepository;
        this.appointmentRepository = appointmentRepository;
        this.userRepository = userRepository;
        this.roleRepository = roleRepository;
        this.passwordEncoder = passwordEncoder;
        this.auditService = auditService;
    }

    public List<DoctorDto> listDoctors(Long departmentId, boolean availableOnly) {
        List<Doctor> doctors;
        if (departmentId != null) {
            doctors = availableOnly
                    ? doctorRepository.findByDepartmentIdAndAvailableTrue(departmentId)
                    : doctorRepository.findByDepartmentId(departmentId);
        } else {
            doctors = availableOnly
                    ? doctorRepository.findByAvailableTrueOrderByFullNameAsc()
                    : doctorRepository.findAll();
        }
        return doctors.stream().map(this::toDto).toList();
    }

    public DoctorDto getDoctor(Long id) {
        validateDoctorId(id);
        return toDto(doctorRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Doctor not found")));
    }

    @Transactional
    public DoctorDto createDoctor(DoctorRequest req) {
        validateDoctorMetrics(req);
        Department dept = departmentRepository.findById(req.departmentId())
                .orElseThrow(() -> new ResourceNotFoundException("Department not found"));

        Doctor doc = new Doctor();
        doc.setDoctorCode(generateDoctorCode());
        doc.setDepartment(dept);
        doc.setFullName(req.fullName().trim());
        doc.setSpecialization(req.specialization().trim());
        doc.setQualification(req.qualification().trim());
        doc.setExperienceYears(req.experienceYears());
        doc.setPhone(req.phone().trim());
        doc.setEmail(req.email().trim().toLowerCase());
        doc.setConsultationFee(req.consultationFee());
        doc.setBio(req.bio());
        doc.setProfilePhotoUrl(req.profilePhotoUrl());
        doc.setAvailable(req.available() == null || req.available());

        if (req.username() != null && !req.username().isBlank() && req.password() != null && !req.password().isBlank()) {
            if (userRepository.existsByUsername(req.username().trim())) {
                throw new ConflictException("Username already exists");
            }
            if (userRepository.existsByEmail(doc.getEmail())) {
                throw new ConflictException("Email already exists");
            }
            Role docRole = roleRepository.findByName(RoleName.DOCTOR)
                    .orElseThrow(() -> new ResourceNotFoundException("DOCTOR role not found"));
            User u = new User();
            u.setUsername(req.username().trim());
            u.setEmail(doc.getEmail());
            u.setPasswordHash(passwordEncoder.encode(req.password()));
            u.setFullName(doc.getFullName());
            u.setPhone(doc.getPhone());
            u.setRole(docRole);
            u.setProfilePhotoUrl(doc.getProfilePhotoUrl());
            u.setActive(true);
            u = userRepository.save(u);
            doc.setUser(u);
        }

        doc = doctorRepository.save(doc);

        // Create default weekday availability (Mon-Fri 09:00-17:00) so newly added doctors are immediately bookable
        for (DayOfWeek day : List.of(DayOfWeek.MONDAY, DayOfWeek.TUESDAY, DayOfWeek.WEDNESDAY, DayOfWeek.THURSDAY, DayOfWeek.FRIDAY)) {
            DoctorAvailability av = new DoctorAvailability();
            av.setDoctor(doc);
            av.setDayOfWeek(day);
            av.setStartTime(LocalTime.of(9, 0));
            av.setEndTime(LocalTime.of(17, 0));
            av.setSlotDurationMinutes(30);
            av.setActive(true);
            availabilityRepository.save(av);
        }

        auditService.log("CREATE_DOCTOR", "DOCTOR", doc.getDoctorCode(), "Created doctor " + doc.getFullName());
        return toDto(doc);
    }

    @Transactional
    public DoctorDto updateDoctor(Long id, DoctorRequest req) {
        validateDoctorId(id);
        validateDoctorMetrics(req);
        Doctor doc = doctorRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Doctor not found"));
        Department dept = departmentRepository.findById(req.departmentId())
                .orElseThrow(() -> new ResourceNotFoundException("Department not found"));
        doc.setDepartment(dept);
        doc.setFullName(req.fullName().trim());
        doc.setSpecialization(req.specialization().trim());
        doc.setQualification(req.qualification().trim());
        doc.setExperienceYears(req.experienceYears());
        doc.setPhone(req.phone().trim());
        doc.setEmail(req.email().trim().toLowerCase());
        doc.setConsultationFee(req.consultationFee());
        doc.setBio(req.bio());
        doc.setProfilePhotoUrl(req.profilePhotoUrl());
        if (req.available() != null) doc.setAvailable(req.available());
        doc = doctorRepository.save(doc);

        auditService.log("UPDATE_DOCTOR", "DOCTOR", doc.getDoctorCode(), "Updated doctor profile " + doc.getFullName());
        return toDto(doc);
    }

    public List<AvailabilityDto> getAvailability(Long doctorId) {
        return availabilityRepository.findByDoctorIdOrderByDayOfWeekAscStartTimeAsc(doctorId)
                .stream()
                .map(a -> new AvailabilityDto(a.getId(), doctorId, a.getDayOfWeek(), a.getStartTime(), a.getEndTime(), a.getSlotDurationMinutes(), a.isActive()))
                .toList();
    }

    @Transactional
    public AvailabilityDto saveAvailability(Long doctorId, AvailabilityRequest req) {
        if (doctorId == null || doctorId <= 0) {
            throw new BadRequestException("Doctor ID must be a positive integer");
        }
        if (req == null || req.dayOfWeek() == null || req.startTime() == null || req.endTime() == null) {
            throw new BadRequestException("Availability day, start time, and end time are required");
        }
        if (!req.endTime().isAfter(req.startTime())) {
            throw new BadRequestException("End time must be after start time");
        }
        Doctor doctor = doctorRepository.findById(doctorId)
                .orElseThrow(() -> new ResourceNotFoundException("Doctor not found"));

        List<DoctorAvailability> daySchedules = availabilityRepository
                .findByDoctorIdOrderByDayOfWeekAscStartTimeAsc(doctorId).stream()
                .filter(existing -> existing.getDayOfWeek() == req.dayOfWeek())
                .toList();
        DoctorAvailability av = daySchedules.stream()
                .filter(existing -> existing.getStartTime().equals(req.startTime()))
                .findFirst()
                .orElseGet(DoctorAvailability::new);
        Long existingAvailabilityId = av.getId();
        boolean overlapsAnotherWindow = daySchedules.stream()
                .filter(existing -> existingAvailabilityId == null
                        || !existing.getId().equals(existingAvailabilityId))
                .anyMatch(existing -> existing.getStartTime().isBefore(req.endTime())
                        && existing.getEndTime().isAfter(req.startTime()));
        if (overlapsAnotherWindow) {
            throw new BadRequestException("Availability windows for the same day cannot overlap");
        }

        int duration = req.slotDurationMinutes() > 0 ? Math.min(120, Math.max(10, req.slotDurationMinutes())) : 30;
        av.setDoctor(doctor);
        av.setDayOfWeek(req.dayOfWeek());
        av.setStartTime(req.startTime());
        av.setEndTime(req.endTime());
        av.setSlotDurationMinutes(duration);
        av.setActive(req.active() == null || req.active());
        av = availabilityRepository.save(av);

        auditService.log("UPDATE_DOCTOR_AVAILABILITY", "DOCTOR", doctor.getDoctorCode(),
                "Updated availability for " + req.dayOfWeek());
        return new AvailabilityDto(av.getId(), doctorId, av.getDayOfWeek(), av.getStartTime(), av.getEndTime(), av.getSlotDurationMinutes(), av.isActive());
    }

    @Transactional
    public void deleteAvailability(Long availabilityId) {
        if (!availabilityRepository.existsById(availabilityId)) {
            throw new ResourceNotFoundException("Availability schedule not found");
        }
        availabilityRepository.deleteById(availabilityId);
    }

    public List<TimeSlotDto> getAvailableSlots(Long doctorId, LocalDate date) {
        if (doctorId == null || doctorId <= 0) {
            throw new BadRequestException("Doctor ID must be a positive integer");
        }
        if (date == null) {
            throw new BadRequestException("Date is required");
        }
        Doctor doctor = doctorRepository.findById(doctorId)
                .orElseThrow(() -> new ResourceNotFoundException("Doctor not found"));
        if (!doctor.isAvailable()) {
            return List.of();
        }
        List<DoctorAvailability> windows = availabilityRepository
                .findByDoctorIdAndDayOfWeekAndActiveTrueOrderByStartTimeAsc(doctorId, date.getDayOfWeek());
        if (windows.isEmpty()) {
            return List.of();
        }

        List<Appointment> bookedAppointments = appointmentRepository
                .findByDoctorIdAndAppointmentDateOrderByStartTimeAsc(doctorId, date)
                .stream()
                .filter(a -> a.getStatus() != AppointmentStatus.CANCELLED && a.getStatus() != AppointmentStatus.NO_SHOW)
                .toList();

        List<TimeSlotDto> slots = new ArrayList<>();
        for (DoctorAvailability w : windows) {
            int duration = Math.max(10, w.getSlotDurationMinutes());
            LocalTime cursor = w.getStartTime();
            while (!cursor.plusMinutes(duration).isAfter(w.getEndTime())) {
                LocalTime slotEnd = cursor.plusMinutes(duration);
                boolean isAvailable = true;
                for (Appointment appointment : bookedAppointments) {
                    if (appointment.getStartTime().isBefore(slotEnd)
                            && appointment.getEndTime().isAfter(cursor)) {
                        isAvailable = false;
                        break;
                    }
                }
                if (date.equals(LocalDate.now()) && !cursor.isAfter(LocalTime.now())) {
                    isAvailable = false;
                }
                slots.add(new TimeSlotDto(cursor, slotEnd, isAvailable));
                cursor = slotEnd;
            }
        }
        return slots;
    }

    private void validateDoctorId(Long id) {
        if (id == null || id <= 0) throw new BadRequestException("Doctor ID must be a positive integer");
    }

    private void validateDoctorMetrics(DoctorRequest req) {
        if (req == null) {
            throw new BadRequestException("Doctor request payload is required");
        }
        requireMaxLength(req.fullName(), 150, "Doctor name");
        requireMaxLength(req.specialization(), 120, "Specialization");
        requireMaxLength(req.qualification(), 200, "Qualification");
        requireMaxLength(req.phone(), 30, "Doctor phone");
        requireMaxLength(req.email(), 150, "Doctor email");
        requireMaxLength(req.profilePhotoUrl(), 500, "Profile photo URL");
        boolean hasUsername = req.username() != null && !req.username().isBlank();
        boolean hasPassword = req.password() != null && !req.password().isBlank();
        if (hasUsername != hasPassword) {
            throw new BadRequestException("Both username and password are required to create a doctor login");
        }
        if (req.experienceYears() < 0) {
            throw new BadRequestException("Experience years cannot be negative");
        }
        if (req.consultationFee() == null || req.consultationFee().signum() < 0) {
            throw new BadRequestException("Consultation fee cannot be negative");
        }
    }

    private void requireMaxLength(String value, int maxLength, String fieldName) {
        if (value != null && value.length() > maxLength) {
            throw new BadRequestException(fieldName + " must not exceed " + maxLength + " characters");
        }
    }

    private String generateDoctorCode() {
        int year = LocalDate.now().getYear();
        long seq = doctorRepository.count() + 1;
        String code;
        do {
            code = String.format("DOC-%d-%04d", year, seq++);
        } while (doctorRepository.existsByDoctorCode(code));
        return code;
    }

    public DoctorDto toDto(Doctor d) {
        return new DoctorDto(
                d.getId(), d.getDoctorCode(),
                d.getUser() != null ? d.getUser().getId() : null,
                d.getDepartment().getId(), d.getDepartment().getName(),
                d.getFullName(), d.getSpecialization(), d.getQualification(),
                d.getExperienceYears(), d.getPhone(), d.getEmail(),
                d.getConsultationFee(), d.getBio(), d.getProfilePhotoUrl(), d.isAvailable()
        );
    }
}

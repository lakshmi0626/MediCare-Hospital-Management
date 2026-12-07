package com.medicare.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;

public class ClinicalDtos {
    public record PatientRequest(
            @NotBlank(message = "Full name is required") String fullName,
            @NotNull(message = "Date of birth is required") LocalDate dateOfBirth,
            @NotBlank(message = "Gender is required") String gender,
            @NotBlank(message = "Phone is required") String phone,
            @Email String email,
            String address,
            String emergencyContactName,
            String emergencyContactPhone,
            String bloodGroup,
            String allergies,
            String chronicConditions
    ) {}

    public record PatientDto(
            Long id,
            String patientCode,
            Long userId,
            String fullName,
            LocalDate dateOfBirth,
            String gender,
            String phone,
            String email,
            String address,
            String emergencyContactName,
            String emergencyContactPhone,
            String bloodGroup,
            String allergies,
            String chronicConditions,
            LocalDate registrationDate,
            boolean active
    ) {}

    public record DoctorRequest(
            @NotBlank(message = "Full name is required") String fullName,
            @NotNull(message = "Department is required") Long departmentId,
            @NotBlank(message = "Specialization is required") String specialization,
            @NotBlank(message = "Qualification is required") String qualification,
            int experienceYears,
            @NotBlank(message = "Phone is required") String phone,
            @NotBlank(message = "Email is required") @Email String email,
            @NotNull BigDecimal consultationFee,
            String bio,
            String profilePhotoUrl,
            Boolean available,
            String username,
            String password
    ) {}

    public record DoctorDto(
            Long id,
            String doctorCode,
            Long userId,
            Long departmentId,
            String departmentName,
            String fullName,
            String specialization,
            String qualification,
            int experienceYears,
            String phone,
            String email,
            BigDecimal consultationFee,
            String bio,
            String profilePhotoUrl,
            boolean available
    ) {}

    public record AvailabilityRequest(
            @NotNull DayOfWeek dayOfWeek,
            @NotNull LocalTime startTime,
            @NotNull LocalTime endTime,
            int slotDurationMinutes,
            Boolean active
    ) {}

    public record AvailabilityDto(
            Long id,
            Long doctorId,
            DayOfWeek dayOfWeek,
            LocalTime startTime,
            LocalTime endTime,
            int slotDurationMinutes,
            boolean active
    ) {}

    public record TimeSlotDto(
            LocalTime startTime,
            LocalTime endTime,
            boolean available
    ) {}

    public record AppointmentRequest(
            @NotNull(message = "Patient is required") Long patientId,
            @NotNull(message = "Doctor is required") Long doctorId,
            Long departmentId,
            @NotNull(message = "Appointment date is required") LocalDate appointmentDate,
            @NotNull(message = "Start time is required") LocalTime startTime,
            LocalTime endTime,
            String reason,
            String notes
    ) {}

    public record RescheduleRequest(
            @NotNull LocalDate appointmentDate,
            @NotNull LocalTime startTime,
            LocalTime endTime,
            String notes
    ) {}

    public record AppointmentDto(
            Long id,
            String appointmentCode,
            Long patientId,
            String patientCode,
            String patientName,
            String patientPhone,
            Long doctorId,
            String doctorCode,
            String doctorName,
            String specialization,
            Long departmentId,
            String departmentName,
            LocalDate appointmentDate,
            LocalTime startTime,
            LocalTime endTime,
            String status,
            String reason,
            String notes,
            boolean reminderSent,
            BigDecimal consultationFee
    ) {}

    public record MedicalRecordRequest(
            @NotNull Long patientId,
            Long doctorId,
            Long appointmentId,
            String chiefComplaint,
            String symptoms,
            @NotBlank(message = "Diagnosis is required") String diagnosis,
            String treatmentNotes,
            LocalDate followUpDate,
            String careInstructions
    ) {}

    public record MedicalRecordDto(
            Long id,
            String recordCode,
            Long patientId,
            String patientName,
            String patientCode,
            Long doctorId,
            String doctorName,
            Long appointmentId,
            LocalDateTime visitDate,
            String chiefComplaint,
            String symptoms,
            String diagnosis,
            String treatmentNotes,
            LocalDate followUpDate,
            String careInstructions
    ) {}

    public record VitalSignsRequest(
            @NotNull Long patientId,
            Long appointmentId,
            BigDecimal temperatureCelsius,
            Integer bloodPressureSystolic,
            Integer bloodPressureDiastolic,
            Integer pulseRate,
            Integer oxygenSaturation,
            Integer respiratoryRate,
            BigDecimal weightKg,
            BigDecimal heightCm,
            String careNotes
    ) {}

    public record VitalSignsDto(
            Long id,
            Long patientId,
            String patientName,
            Long appointmentId,
            String recordedByName,
            BigDecimal temperatureCelsius,
            Integer bloodPressureSystolic,
            Integer bloodPressureDiastolic,
            Integer pulseRate,
            Integer oxygenSaturation,
            Integer respiratoryRate,
            BigDecimal weightKg,
            BigDecimal heightCm,
            String careNotes,
            LocalDateTime recordedAt
    ) {}

    public record PrescriptionItemRequest(
            Long medicineId,
            @NotBlank String medicineName,
            @NotBlank String dosage,
            @NotBlank String frequency,
            @NotBlank String duration,
            int quantity,
            String instructions
    ) {}

    public record PrescriptionRequest(
            @NotNull Long patientId,
            Long doctorId,
            Long medicalRecordId,
            Long appointmentId,
            String notes,
            @NotNull List<PrescriptionItemRequest> items
    ) {}

    public record PrescriptionItemDto(
            Long id,
            Long medicineId,
            String medicineName,
            String dosage,
            String frequency,
            String duration,
            int quantity,
            String instructions
    ) {}

    public record PrescriptionDto(
            Long id,
            String prescriptionCode,
            Long patientId,
            String patientCode,
            String patientName,
            Long doctorId,
            String doctorName,
            String doctorSpecialization,
            Long appointmentId,
            LocalDate prescriptionDate,
            String notes,
            boolean dispensed,
            List<PrescriptionItemDto> items
    ) {}

    public record AdmissionRequest(
            @NotNull Long patientId,
            Long doctorId,
            Long departmentId,
            Long assignedNurseUserId,
            @NotBlank String wardName,
            @NotBlank String bedNumber,
            String reason,
            String careNotes
    ) {}

    public record AdmissionDto(
            Long id,
            String admissionCode,
            Long patientId,
            String patientCode,
            String patientName,
            Long doctorId,
            String doctorName,
            Long departmentId,
            String departmentName,
            Long assignedNurseUserId,
            String assignedNurseName,
            String wardName,
            String bedNumber,
            LocalDateTime admissionDate,
            LocalDateTime dischargeDate,
            String status,
            String reason,
            String careNotes
    ) {}
}

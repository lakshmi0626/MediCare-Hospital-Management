package com.medicare;

import com.medicare.dto.ClinicalDtos.AppointmentRequest;
import com.medicare.dto.ClinicalDtos.AvailabilityRequest;
import com.medicare.dto.ClinicalDtos.DoctorDto;
import com.medicare.dto.ClinicalDtos.DoctorRequest;
import com.medicare.exception.BadRequestException;
import com.medicare.exception.ResourceNotFoundException;
import com.medicare.service.AppointmentService;
import com.medicare.service.DoctorService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.temporal.TemporalAdjusters;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
class DoctorServiceUnitTest {

    @Autowired
    private DoctorService doctorService;

    @Autowired
    private AppointmentService appointmentService;

    @Test
    void rejectsMissingAppointmentAndReschedulePayloads() {
        assertThatThrownBy(() -> appointmentService.bookAppointment(null, null))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("Appointment request is required");
        assertThatThrownBy(() -> appointmentService.rescheduleAppointment(1L, null, null))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("Reschedule request");
        assertThatThrownBy(() -> appointmentService.bookAppointment(
                new AppointmentRequest(null, 1L, null, LocalDate.now().plusDays(1), LocalTime.of(10, 0), null, null, null), null))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("Patient, doctor");
    }

    @Test
    void rejectsNullAndNonPositiveDoctorProfileIdsBeforeRepositoryLookup() {
        assertThatThrownBy(() -> doctorService.getDoctor(null))
                .isInstanceOf(BadRequestException.class).hasMessageContaining("Doctor ID");
        assertThatThrownBy(() -> doctorService.getDoctor(0L))
                .isInstanceOf(BadRequestException.class).hasMessageContaining("Doctor ID");
        assertThatThrownBy(() -> doctorService.updateDoctor(-1L, null))
                .isInstanceOf(BadRequestException.class).hasMessageContaining("Doctor ID");
    }

    @Test
    void rejectsMissingDoctorPayloadAndFieldsBeyondDatabaseColumnLengths() {
        assertThatThrownBy(() -> doctorService.createDoctor(null))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("payload is required");

        DoctorRequest longName = new DoctorRequest(
                "D".repeat(151), 1L, "Cardiology", "MD", 5, "9876543210", "long.name@medicare.example",
                new BigDecimal("500.00"), null, null, true, null, null);
        DoctorRequest longSpecialization = new DoctorRequest(
                "Dr. Length", 1L, "S".repeat(121), "MD", 5, "9876543210", "long.spec@medicare.example",
                new BigDecimal("500.00"), null, null, true, null, null);

        assertThatThrownBy(() -> doctorService.createDoctor(longName))
                .isInstanceOf(BadRequestException.class).hasMessageContaining("150 characters");
        assertThatThrownBy(() -> doctorService.createDoctor(longSpecialization))
                .isInstanceOf(BadRequestException.class).hasMessageContaining("120 characters");
    }

    @Test
    void rejectsNegativeDoctorFeeOrExperienceAndMissingAvailability() {
        DoctorRequest negativeFee = new DoctorRequest(
                "Dr. Neg", 1L, "Cardiology", "MD", 5, "9876543210", "neg@medicare.example",
                new BigDecimal("-10.00"), null, null, true, null, null);
        assertThatThrownBy(() -> doctorService.createDoctor(negativeFee))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("Consultation fee");

        DoctorRequest negativeExp = new DoctorRequest(
                "Dr. Neg", 1L, "Cardiology", "MD", -1, "9876543210", "neg2@medicare.example",
                new BigDecimal("500.00"), null, null, true, null, null);
        assertThatThrownBy(() -> doctorService.createDoctor(negativeExp))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("Experience");

        assertThatThrownBy(() -> doctorService.deleteAvailability(999999L))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void marksEverySlotOverlappingAnExistingAppointmentAsUnavailable() {
        LocalDate monday = LocalDate.now().with(TemporalAdjusters.next(DayOfWeek.MONDAY)).plusWeeks(1);
        appointmentService.bookAppointment(new AppointmentRequest(
                1L, 1L, null, monday, LocalTime.of(9, 10), LocalTime.of(9, 40), "Overlap test", null), null);

        var slots = doctorService.getAvailableSlots(1L, monday);
        assertThat(slots).filteredOn(slot -> slot.startTime().equals(LocalTime.of(9, 0)))
                .singleElement().extracting("available").isEqualTo(false);
        assertThat(slots).filteredOn(slot -> slot.startTime().equals(LocalTime.of(9, 30)))
                .singleElement().extracting("available").isEqualTo(false);
    }

    @Test
    void rejectsInvalidDoctorIdWhenListingAvailableSlots() {
        assertThatThrownBy(() -> doctorService.getAvailableSlots(null, LocalDate.now().plusDays(1)))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("Doctor ID");
        assertThatThrownBy(() -> doctorService.getAvailableSlots(0L, LocalDate.now().plusDays(1)))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("Doctor ID");
    }

    @Test
    void rejectsMissingAvailabilityPayloadAndInvalidDoctorId() {
        assertThatThrownBy(() -> doctorService.saveAvailability(1L, null))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("Availability day");
        assertThatThrownBy(() -> doctorService.saveAvailability(null,
                new AvailabilityRequest(DayOfWeek.MONDAY, LocalTime.of(9, 0), LocalTime.of(10, 0), 30, true)))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("Doctor ID");
        assertThatThrownBy(() -> doctorService.saveAvailability(1L,
                new AvailabilityRequest(null, LocalTime.of(9, 0), LocalTime.of(10, 0), 30, true)))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("Availability day");
    }

    @Test
    void rejectsOverlappingAvailabilityWindowsForTheSameDay() {
        DoctorDto created = doctorService.createDoctor(new DoctorRequest(
                "Dr. Schedule", 1L, "Cardiology", "DM", 8, "9876501235", "schedule.doc@medicare.example",
                new BigDecimal("700.00"), null, null, true, null, null));
        doctorService.saveAvailability(created.id(),
                new AvailabilityRequest(DayOfWeek.MONDAY, LocalTime.of(9, 0), LocalTime.of(12, 0), 30, true));

        assertThatThrownBy(() -> doctorService.saveAvailability(created.id(),
                new AvailabilityRequest(DayOfWeek.MONDAY, LocalTime.of(11, 0), LocalTime.of(13, 0), 30, true)))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("cannot overlap");
    }

    @Test
    void rejectsIncompleteDoctorLoginCredentials() {
        DoctorRequest usernameOnly = new DoctorRequest(
                "Dr. Login", 1L, "Cardiology", "MD", 5, "9876501236", "login.doc@medicare.example",
                new BigDecimal("500.00"), null, null, true, "doctor.login", null);
        assertThatThrownBy(() -> doctorService.createDoctor(usernameOnly))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("Both username and password are required");

        DoctorRequest passwordOnly = new DoctorRequest(
                "Dr. Login", 1L, "Cardiology", "MD", 5, "9876501237", "login2.doc@medicare.example",
                new BigDecimal("500.00"), null, null, true, null, "StrongPass@123");
        assertThatThrownBy(() -> doctorService.createDoctor(passwordOnly))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("Both username and password are required");
    }

    @Test
    void createsDoctorWithUniqueCodeAndClampsSlotDuration() {
        DoctorDto created = doctorService.createDoctor(new DoctorRequest(
                "Dr. Valid", 1L, "Cardiology", "DM", 8, "9876501234", "valid.doc@medicare.example",
                new BigDecimal("700.00"), null, null, true, null, null));
        assertThat(created.doctorCode()).startsWith("DOC-");

        var saved = doctorService.saveAvailability(
                created.id(),
                new AvailabilityRequest(DayOfWeek.SATURDAY, LocalTime.of(10, 0), LocalTime.of(12, 0), 5, true));
        assertThat(saved.slotDurationMinutes()).isEqualTo(10);
    }
}

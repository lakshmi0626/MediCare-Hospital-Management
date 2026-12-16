package com.medicare;

import com.medicare.dto.ClinicalDtos.AppointmentDto;
import com.medicare.dto.ClinicalDtos.AppointmentRequest;
import com.medicare.dto.ClinicalDtos.RescheduleRequest;
import com.medicare.dto.OperationsDtos.LabResultRequest;
import com.medicare.dto.OperationsDtos.LabTestCatalogRequest;
import com.medicare.dto.OperationsDtos.LabTestDto;
import com.medicare.dto.OperationsDtos.LabTestRequest;
import com.medicare.exception.BadRequestException;
import com.medicare.service.AppointmentService;
import com.medicare.service.LabService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalTime;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
class ClinicalWorkflowUnitTest {

    @Autowired
    private AppointmentService appointmentService;

    @Autowired
    private LabService labService;

    @Test
    void appointmentServiceRejectsPastDatesInvalidRescheduleAndClosedReminders() {
        LocalDate yesterday = LocalDate.now().minusDays(1);
        AppointmentRequest pastReq = new AppointmentRequest(
                1L, 1L, null, yesterday, LocalTime.of(10, 0), LocalTime.of(10, 30), "Past visit", null);

        assertThatThrownBy(() -> appointmentService.bookAppointment(pastReq, null))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("past");

        LocalDate today = LocalDate.now();
        LocalTime pastTime = LocalTime.now().minusMinutes(1);
        assertThatThrownBy(() -> appointmentService.bookAppointment(
                new AppointmentRequest(1L, 1L, null, today, pastTime, pastTime.plusMinutes(30), "Late booking", null),
                null))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("time cannot be in the past");

        LocalDate futureDate = LocalDate.now().plusDays(15);
        AppointmentDto created = appointmentService.bookAppointment(
                new AppointmentRequest(1L, 1L, null, futureDate, LocalTime.of(16, 0), LocalTime.of(16, 30), "Checkup", null),
                null);
        assertThat(created.appointmentCode()).startsWith("APT-");

        assertThatThrownBy(() -> appointmentService.rescheduleAppointment(
                created.id(),
                new RescheduleRequest(today, pastTime, pastTime.plusMinutes(30), null),
                null))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("time cannot be in the past");

        // Invalid end time on reschedule -> 400
        assertThatThrownBy(() -> appointmentService.rescheduleAppointment(
                created.id(),
                new RescheduleRequest(futureDate.plusDays(1), LocalTime.of(11, 0), LocalTime.of(10, 30), null),
                null))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("End time");

        // A no-show is terminal and must not be reopened through rescheduling.
        appointmentService.updateStatus(created.id(), "NO_SHOW", null);
        assertThatThrownBy(() -> appointmentService.rescheduleAppointment(
                created.id(),
                new RescheduleRequest(futureDate.plusDays(1), LocalTime.of(11, 0), LocalTime.of(11, 30), null),
                null))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("no-show");

        // A separate cancelled appointment retains the closed-reminder regression coverage.
        AppointmentDto cancelled = appointmentService.bookAppointment(
                new AppointmentRequest(1L, 1L, null, futureDate, LocalTime.of(17, 0), LocalTime.of(17, 30), "Cancelled visit", null),
                null);
        appointmentService.updateStatus(cancelled.id(), "CANCELLED", null);

        assertThatThrownBy(() -> appointmentService.sendReminder(cancelled.id()))
                .isInstanceOf(BadRequestException.class);

        assertThatThrownBy(() -> appointmentService.updateStatus(cancelled.id(), "SCHEDULED", null))
                .isInstanceOf(BadRequestException.class);
    }

    @Test
    void appointmentBookingRejectsNonPositivePatientDoctorAndDepartmentIds() {
        LocalDate date = LocalDate.now().plusDays(10);
        assertThatThrownBy(() -> appointmentService.bookAppointment(
                new AppointmentRequest(0L, 1L, null, date, LocalTime.of(10, 0), null, "Checkup", null), null))
                .isInstanceOf(BadRequestException.class).hasMessageContaining("Patient ID");
        assertThatThrownBy(() -> appointmentService.bookAppointment(
                new AppointmentRequest(1L, -1L, null, date, LocalTime.of(10, 0), null, "Checkup", null), null))
                .isInstanceOf(BadRequestException.class).hasMessageContaining("Doctor ID");
        assertThatThrownBy(() -> appointmentService.bookAppointment(
                new AppointmentRequest(1L, 1L, 0L, date, LocalTime.of(10, 0), null, "Checkup", null), null))
                .isInstanceOf(BadRequestException.class).hasMessageContaining("Department ID");
    }

    @Test
    void appointmentBookingRejectsOverlongReasonAndNotesBeforeDatabaseAccess() {
        String longText = "x".repeat(2001);
        AppointmentRequest longReason = new AppointmentRequest(
                1L, 1L, null, LocalDate.now().plusDays(5), LocalTime.of(10, 0),
                LocalTime.of(10, 30), longText, null);
        AppointmentRequest longNotes = new AppointmentRequest(
                1L, 1L, null, LocalDate.now().plusDays(5), LocalTime.of(10, 0),
                LocalTime.of(10, 30), "Checkup", longText);

        assertThatThrownBy(() -> appointmentService.bookAppointment(longReason, null))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("reason")
                .hasMessageContaining("2000");
        assertThatThrownBy(() -> appointmentService.bookAppointment(longNotes, null))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("notes")
                .hasMessageContaining("2000");
    }

    @Test
    void appointmentOperationsRejectNullAndNonPositiveIds() {
        assertThatThrownBy(() -> appointmentService.getAppointment(null, null))
                .isInstanceOf(BadRequestException.class).hasMessageContaining("Appointment ID");
        assertThatThrownBy(() -> appointmentService.rescheduleAppointment(0L, null, null))
                .isInstanceOf(BadRequestException.class).hasMessageContaining("Appointment ID");
        assertThatThrownBy(() -> appointmentService.updateStatus(-1L, "CANCELLED", null))
                .isInstanceOf(BadRequestException.class).hasMessageContaining("Appointment ID");
        assertThatThrownBy(() -> appointmentService.sendReminder(null))
                .isInstanceOf(BadRequestException.class).hasMessageContaining("Appointment ID");
    }

    @Test
    void appointmentStatusUpdateRejectsMissingStatusInsteadOfFailingWithNullPointer() {
        assertThatThrownBy(() -> appointmentService.updateStatus(1L, null, null))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("required");
        assertThatThrownBy(() -> appointmentService.updateStatus(1L, "   ", null))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("required");
    }

    @Test
    void labCatalogRejectsMissingBlankOversizedAndInvalidValues() {
        assertThatThrownBy(() -> labService.createCatalogItem(null))
                .isInstanceOf(BadRequestException.class).hasMessageContaining("request is required");
        assertThatThrownBy(() -> labService.createCatalogItem(new LabTestCatalogRequest(
                " ", "CBC", "Hematology", "Blood", null, "g/dL", new java.math.BigDecimal("10.00"), 24, true)))
                .isInstanceOf(BadRequestException.class).hasMessageContaining("Test code");
        assertThatThrownBy(() -> labService.createCatalogItem(new LabTestCatalogRequest(
                "CBC", "C".repeat(151), "Hematology", "Blood", null, "g/dL", new java.math.BigDecimal("10.00"), 24, true)))
                .isInstanceOf(BadRequestException.class).hasMessageContaining("150 characters");
        assertThatThrownBy(() -> labService.createCatalogItem(new LabTestCatalogRequest(
                "CBC", "Complete Blood Count", "Hematology", "Blood", null, "g/dL", new java.math.BigDecimal("-1.00"), 24, true)))
                .isInstanceOf(BadRequestException.class).hasMessageContaining("fee");
        assertThatThrownBy(() -> labService.createCatalogItem(new LabTestCatalogRequest(
                "CBC", "Complete Blood Count", "Hematology", "Blood", null, "g/dL", new java.math.BigDecimal("10.00"), 0, true)))
                .isInstanceOf(BadRequestException.class).hasMessageContaining("Turnaround");
    }

    @Test
    void labRequestRejectsMissingPatientAndUnknownLinkedRecords() {
        assertThatThrownBy(() -> labService.createLabRequest(null, null))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("patient ID");
        assertThatThrownBy(() -> labService.createLabRequest(
                new LabTestRequest(null, null, null, null, "CBC", "Hematology", null, "ROUTINE", null), null))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("patient ID");
        assertThatThrownBy(() -> labService.createLabRequest(
                new LabTestRequest(1L, 999999L, null, null, "CBC", "Hematology", null, "ROUTINE", null), null))
                .isInstanceOf(com.medicare.exception.ResourceNotFoundException.class)
                .hasMessageContaining("Doctor");
        assertThatThrownBy(() -> labService.createLabRequest(
                new LabTestRequest(1L, null, 999999L, null, "CBC", "Hematology", null, "ROUTINE", null), null))
                .isInstanceOf(com.medicare.exception.ResourceNotFoundException.class)
                .hasMessageContaining("Appointment");
        assertThatThrownBy(() -> labService.createLabRequest(
                new LabTestRequest(1L, null, null, null, "CBC", "Hematology", 999999L, "ROUTINE", null), null))
                .isInstanceOf(com.medicare.exception.ResourceNotFoundException.class)
                .hasMessageContaining("Technician");
    }

    @Test
    void labRequestRejectsNonPositiveOptionalLinkedRecordIds() {
        assertThatThrownBy(() -> labService.createLabRequest(
                new LabTestRequest(1L, 0L, null, null, "CBC", "Hematology", null, "ROUTINE", null), null))
                .isInstanceOf(BadRequestException.class).hasMessageContaining("Doctor ID");
        assertThatThrownBy(() -> labService.createLabRequest(
                new LabTestRequest(1L, null, -1L, null, "CBC", "Hematology", null, "ROUTINE", null), null))
                .isInstanceOf(BadRequestException.class).hasMessageContaining("Appointment ID");
        assertThatThrownBy(() -> labService.createLabRequest(
                new LabTestRequest(1L, null, null, 0L, "CBC", "Hematology", null, "ROUTINE", null), null))
                .isInstanceOf(BadRequestException.class).hasMessageContaining("Catalog test ID");
        assertThatThrownBy(() -> labService.createLabRequest(
                new LabTestRequest(1L, null, null, null, "CBC", "Hematology", -2L, "ROUTINE", null), null))
                .isInstanceOf(BadRequestException.class).hasMessageContaining("Technician user ID");
    }

    @Test
    void labOperationsRejectInvalidIdsAndMissingResultPayloads() {
        assertThatThrownBy(() -> labService.getLabTest(0L, null))
                .isInstanceOf(BadRequestException.class).hasMessageContaining("Lab test ID");
        assertThatThrownBy(() -> labService.updateStatus(-1L, "PROCESSING", null, null))
                .isInstanceOf(BadRequestException.class).hasMessageContaining("Lab test ID");
        assertThatThrownBy(() -> labService.updateStatus(1L, "PROCESSING", 0L, null))
                .isInstanceOf(BadRequestException.class).hasMessageContaining("Technician user ID");
        assertThatThrownBy(() -> labService.enterResult(1L, null, null))
                .isInstanceOf(BadRequestException.class).hasMessageContaining("result value");
        assertThatThrownBy(() -> labService.loadReportFile(null, null))
                .isInstanceOf(BadRequestException.class).hasMessageContaining("Lab test ID");
    }

    @Test
    void labServiceRejectsInvalidStatusFiltersAndTerminalTransitions() {
        assertThatThrownBy(() -> labService.listLabRequests(null, "BOGUS_STATUS", null))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("Invalid lab status");
        assertThatThrownBy(() -> labService.updateStatus(1L, null, null, null))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("required");

        LabTestDto lab = labService.createLabRequest(
                new LabTestRequest(1L, 1L, null, null, "Thyroid Panel", "Endocrinology", null, "ROUTINE", "Morning fasting"),
                null);
        assertThat(lab.requestCode()).startsWith("LAB-");

        // A request cannot skip specimen collection and processing.
        assertThatThrownBy(() -> labService.updateStatus(lab.id(), "DELIVERED", null, null))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("Invalid lab status transition");
        labService.updateStatus(lab.id(), "SAMPLE_COLLECTED", null, null);
        assertThatThrownBy(() -> labService.updateStatus(lab.id(), "REQUESTED", null, null))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("Invalid lab status transition");
        labService.updateStatus(lab.id(), "PROCESSING", null, null);

        labService.enterResult(
                lab.id(),
                new LabResultRequest("2.4", "0.4-4.0", "mIU/L", "NORMAL", null),
                null);

        // Completed lab test cannot revert to PROCESSING
        assertThatThrownBy(() -> labService.updateStatus(lab.id(), "PROCESSING", null, null))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("DELIVERED");

        // Transitioning COMPLETED -> DELIVERED succeeds, then DELIVERED is immutable
        labService.updateStatus(lab.id(), "DELIVERED", null, null);

        assertThatThrownBy(() -> labService.updateStatus(lab.id(), "COMPLETED", null, null))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("delivered");

        assertThatThrownBy(() -> labService.enterResult(
                lab.id(),
                new LabResultRequest("2.5", "0.4-4.0", "mIU/L", "NORMAL", null),
                null))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("delivered");
    }
}

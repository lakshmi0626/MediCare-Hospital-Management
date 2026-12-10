package com.medicare;

import com.medicare.dto.ClinicalDtos.AdmissionDto;
import com.medicare.dto.ClinicalDtos.AdmissionRequest;
import com.medicare.dto.ClinicalDtos.PrescriptionItemRequest;
import com.medicare.dto.ClinicalDtos.PrescriptionRequest;
import com.medicare.exception.BadRequestException;
import com.medicare.exception.ConflictException;
import com.medicare.service.ClinicalService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
class ClinicalServiceUnitTest {

    @Autowired
    private ClinicalService clinicalService;

    @Test
    void rejectsMissingClinicalMutationPayloads() {
        assertThatThrownBy(() -> clinicalService.createMedicalRecord(null, null))
                .isInstanceOf(BadRequestException.class).hasMessageContaining("Medical record request");
        assertThatThrownBy(() -> clinicalService.recordVitals(null, null))
                .isInstanceOf(BadRequestException.class).hasMessageContaining("Vitals request");
        assertThatThrownBy(() -> clinicalService.createPrescription(null, null))
                .isInstanceOf(BadRequestException.class).hasMessageContaining("Prescription request");
        assertThatThrownBy(() -> clinicalService.createAdmission(null))
                .isInstanceOf(BadRequestException.class).hasMessageContaining("Admission request");
    }

    @Test
    void rejectsNonPositiveAdmissionPatientAndOptionalLinkedIds() {
        assertThatThrownBy(() -> clinicalService.createAdmission(new AdmissionRequest(
                0L, 1L, 1L, null, "Ward-A", "B-01", "Admission", null)))
                .isInstanceOf(BadRequestException.class).hasMessageContaining("valid patient ID");
        assertThatThrownBy(() -> clinicalService.createAdmission(new AdmissionRequest(
                1L, 0L, 1L, null, "Ward-A", "B-02", "Admission", null)))
                .isInstanceOf(BadRequestException.class).hasMessageContaining("Doctor ID");
        assertThatThrownBy(() -> clinicalService.createAdmission(new AdmissionRequest(
                1L, 1L, -1L, null, "Ward-A", "B-03", "Admission", null)))
                .isInstanceOf(BadRequestException.class).hasMessageContaining("Department ID");
    }

    @Test
    void preventsTransferredAdmissionsFromBeingReopened() {
        AdmissionDto admission = clinicalService.createAdmission(new AdmissionRequest(
                1L, 1L, 1L, null, "Ward-Transfer", "T-01", "Transfer care", null));
        AdmissionDto transferred = clinicalService.updateCareNotes(admission.id(), null, "TRANSFERRED");
        assertThat(transferred.status()).isEqualTo("TRANSFERRED");
        assertThatThrownBy(() -> clinicalService.updateCareNotes(admission.id(), null, "ADMITTED"))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("terminal transferred");
        assertThat(clinicalService.updateCareNotes(admission.id(), "Handover recorded", "TRANSFERRED").status())
                .isEqualTo("TRANSFERRED");
    }

    @Test
    void preventsDoubleBedOccupancyAndDischargedReopening() {
        AdmissionDto first = clinicalService.createAdmission(new AdmissionRequest(
                1L, 1L, 1L, null, "ICU-East", "B-99", "Observation", "Monitor vitals"));
        assertThat(first.admissionCode()).startsWith("ADM-");

        // Same ward + bed while ADMITTED -> ConflictException
        assertThatThrownBy(() -> clinicalService.createAdmission(new AdmissionRequest(
                2L, 1L, 1L, null, "icu-east", "b-99", "Observation", null)))
                .isInstanceOf(ConflictException.class)
                .hasMessageContaining("occupied");

        // Invalid status -> BadRequestException
        assertThatThrownBy(() -> clinicalService.updateCareNotes(first.id(), null, "UNKNOWN_STATE"))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("Invalid admission status");

        // Discharge and verify reopening fails, while reusing the freed bed succeeds
        AdmissionDto discharged = clinicalService.updateCareNotes(first.id(), "Discharged stable", "DISCHARGED");
        assertThat(discharged.status()).isEqualTo("DISCHARGED");
        assertThat(discharged.dischargeDate()).isNotNull();

        assertThatThrownBy(() -> clinicalService.updateCareNotes(first.id(), null, "ADMITTED"))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("reopen");

        AdmissionDto reused = clinicalService.createAdmission(new AdmissionRequest(
                2L, 1L, 1L, null, "ICU-East", "B-99", "Post-op", null));
        assertThat(reused.status()).isEqualTo("ADMITTED");
    }

    @Test
    void rejectsNonPositivePrescriptionLinkedRecordIds() {
        PrescriptionRequest invalidPatient = new PrescriptionRequest(
                0L, 1L, null, null, null,
                List.of(new PrescriptionItemRequest(null, "Paracetamol", "500mg", "BID", "5 days", 2, null)));
        assertThatThrownBy(() -> clinicalService.createPrescription(invalidPatient, null))
                .isInstanceOf(BadRequestException.class).hasMessageContaining("Patient ID");
        PrescriptionRequest invalidAppointment = new PrescriptionRequest(
                1L, 1L, null, -1L, null,
                List.of(new PrescriptionItemRequest(null, "Paracetamol", "500mg", "BID", "5 days", 2, null)));
        assertThatThrownBy(() -> clinicalService.createPrescription(invalidAppointment, null))
                .isInstanceOf(BadRequestException.class).hasMessageContaining("Appointment ID");
        PrescriptionRequest invalidMedicine = new PrescriptionRequest(
                1L, 1L, null, null, null,
                List.of(new PrescriptionItemRequest(0L, null, "500mg", "BID", "5 days", 2, null)));
        assertThatThrownBy(() -> clinicalService.createPrescription(invalidMedicine, null))
                .isInstanceOf(BadRequestException.class).hasMessageContaining("Medicine ID");
    }

    @Test
    void rejectsIncompletePrescriptionItemsAndNonPositiveQuantities() {
        PrescriptionRequest missingDosage = new PrescriptionRequest(
                1L, 1L, null, null, null,
                List.of(new PrescriptionItemRequest(null, "Paracetamol", " ", "BID", "5 days", 2, null)));
        assertThatThrownBy(() -> clinicalService.createPrescription(missingDosage, null))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("dosage, frequency, and duration");

        PrescriptionRequest zeroQuantity = new PrescriptionRequest(
                1L, 1L, null, null, null,
                List.of(new PrescriptionItemRequest(null, "Paracetamol", "500mg", "BID", "5 days", 0, null)));
        assertThatThrownBy(() -> clinicalService.createPrescription(zeroQuantity, null))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("quantity must be positive");
    }

    @Test
    void rejectsBlankMedicineNameWhenNoMedicineIdProvided() {
        PrescriptionRequest invalidRx = new PrescriptionRequest(
                1L, 1L, null, null, "Notes",
                List.of(new PrescriptionItemRequest(null, "   ", "500mg", "BID", "5 days", 10, null)));

        assertThatThrownBy(() -> clinicalService.createPrescription(invalidRx, null))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("Medicine ID or medicine name");
    }
}

package com.medicare;

import com.medicare.dto.ClinicalDtos.PatientDto;
import com.medicare.dto.ClinicalDtos.PatientRequest;
import com.medicare.exception.BadRequestException;
import com.medicare.service.PatientService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
class PatientServiceValidationTest {

    @Autowired
    private PatientService patientService;

    @Test
    void rejectsBlankRequiredPatientProfileFieldsWithControlledErrors() {
        PatientRequest blankName = new PatientRequest(
                "   ", null, "Female", "9876543210", null, null, null, null, null, null, null);
        assertThatThrownBy(() -> patientService.createPatient(blankName))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("name is required");

        PatientRequest blankGender = new PatientRequest(
                "Test Patient", null, "  ", "9876543210", null, null, null, null, null, null, null);
        assertThatThrownBy(() -> patientService.createPatient(blankGender))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("gender is required");

        PatientRequest blankPhone = new PatientRequest(
                "Test Patient", null, "Female", "  ", null, null, null, null, null, null, null);
        assertThatThrownBy(() -> patientService.createPatient(blankPhone))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("phone is required");
    }

    @Test
    void rejectsFutureDateOfBirthAndNormalizesOptionalFields() {
        PatientRequest futureDob = new PatientRequest(
                "Future Baby", LocalDate.now().plusDays(1), "Female", "9876543210",
                null, null, null, null, "o+", null, null);

        assertThatThrownBy(() -> patientService.createPatient(futureDob))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("future");

        PatientDto created = patientService.createPatient(new PatientRequest(
                "  Aarav Sen  ", LocalDate.of(1992, 5, 14), "Male", "9876543211",
                "AARAV@MEDICARE.EXAMPLE", "   ", "  Priya Sen  ", "", " ab+ ", "  Peanuts ", "  "));
        assertThat(created.fullName()).isEqualTo("Aarav Sen");
        assertThat(created.email()).isEqualTo("aarav@medicare.example");
        assertThat(created.bloodGroup()).isEqualTo("AB+");
        assertThat(created.address()).isNull();
        assertThat(created.allergies()).isEqualTo("Peanuts");
        assertThat(created.chronicConditions()).isNull();
    }
    @Test
    void rejectsPatientFieldsLongerThanTheirDatabaseColumnLimits() {
        PatientRequest longName = new PatientRequest(
                "N".repeat(151), LocalDate.of(1990, 1, 1), "Female", "9876543210",
                null, null, null, null, null, null, null);
        PatientRequest longPhone = new PatientRequest(
                "Test Patient", LocalDate.of(1990, 1, 1), "Female", "9".repeat(31),
                null, null, null, null, null, null, null);
        PatientRequest longEmail = new PatientRequest(
                "Test Patient", LocalDate.of(1990, 1, 1), "Female", "9876543210",
                "a".repeat(140) + "@example.com", null, null, null, null, null, null);

        assertThatThrownBy(() -> patientService.createPatient(longName))
                .isInstanceOf(BadRequestException.class).hasMessageContaining("150 characters");
        assertThatThrownBy(() -> patientService.createPatient(longPhone))
                .isInstanceOf(BadRequestException.class).hasMessageContaining("30 characters");
        assertThatThrownBy(() -> patientService.createPatient(longEmail))
                .isInstanceOf(BadRequestException.class).hasMessageContaining("150 characters");
    }

    @Test
    void rejectsPatientDocumentMetadataLongerThanDatabaseColumnsBeforeStorage() {
        assertThatThrownBy(() -> patientService.uploadDocument(1L, null, "T".repeat(201), "REPORT", null, null))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("Document title")
                .hasMessageContaining("200 characters");
        assertThatThrownBy(() -> patientService.uploadDocument(1L, null, "Report", "D".repeat(61), null, null))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("Document type")
                .hasMessageContaining("60 characters");
    }

    @Test
    void rejectsNullAndNonPositivePatientResourceIdsBeforeRepositoryLookup() {
        assertThatThrownBy(() -> patientService.getPatient(null, null))
                .isInstanceOf(BadRequestException.class).hasMessageContaining("Patient ID");
        assertThatThrownBy(() -> patientService.getPatient(0L, null))
                .isInstanceOf(BadRequestException.class).hasMessageContaining("Patient ID");
        assertThatThrownBy(() -> patientService.findAndCheckAccess(-1L, null))
                .isInstanceOf(BadRequestException.class).hasMessageContaining("Patient ID");
    }

    @Test
    void rejectsMissingPatientProfilePayloadWithControlledError() {
        assertThatThrownBy(() -> patientService.createPatient(null))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("payload is required");
    }

    @Test
    void rejectsMalformedOptionalPatientEmailAddresses() {
        PatientRequest malformedEmail = new PatientRequest(
                "Test Patient", null, "Female", "9876543210",
                "not-an-email", null, null, null, null, null, null);

        assertThatThrownBy(() -> patientService.createPatient(malformedEmail))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("email address is invalid");
    }

}

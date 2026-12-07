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
}

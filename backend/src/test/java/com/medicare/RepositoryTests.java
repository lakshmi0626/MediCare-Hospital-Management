package com.medicare;

import com.medicare.entity.*;
import com.medicare.repository.*;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.test.context.ActiveProfiles;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest
@ActiveProfiles("test")
class RepositoryTests {

    @Autowired
    private PatientRepository patientRepository;

    @Autowired
    private MedicineRepository medicineRepository;

    @Autowired
    private MedicineBatchRepository batchRepository;

    @Test
    void searchPatientsAndSumFefoStock() {
        Patient p = new Patient();
        p.setPatientCode("PAT-TEST-001");
        p.setFullName("Kavita Krishnan");
        p.setDateOfBirth(LocalDate.of(1992, 4, 15));
        p.setGender("Female");
        p.setPhone("+91 90000 11111");
        p.setBloodGroup("A+");
        patientRepository.save(p);

        List<Patient> found = patientRepository.searchPatients("kavita", "A+", "Female");
        assertThat(found).hasSize(1);
        assertThat(found.get(0).getPatientCode()).isEqualTo("PAT-TEST-001");

        Medicine med = new Medicine();
        med.setMedicineCode("MED-TEST-01");
        med.setName("Ibuprofen 400mg");
        med.setCategory("Analgesic");
        med.setUnit("Tablet");
        med.setUnitPrice(new BigDecimal("5.00"));
        med = medicineRepository.save(med);

        MedicineBatch expired = new MedicineBatch();
        expired.setMedicine(med);
        expired.setBatchNumber("EXP-01");
        expired.setExpiryDate(LocalDate.now().minusDays(2));
        expired.setQuantityReceived(50);
        expired.setQuantityAvailable(50);
        expired.setPurchasePrice(new BigDecimal("2.00"));
        expired.setSellingPrice(new BigDecimal("5.00"));
        batchRepository.save(expired);

        MedicineBatch valid = new MedicineBatch();
        valid.setMedicine(med);
        valid.setBatchNumber("VAL-01");
        valid.setExpiryDate(LocalDate.now().plusDays(120));
        valid.setQuantityReceived(30);
        valid.setQuantityAvailable(30);
        valid.setPurchasePrice(new BigDecimal("2.00"));
        valid.setSellingPrice(new BigDecimal("5.00"));
        batchRepository.save(valid);

        int available = batchRepository.sumAvailableStock(med.getId(), LocalDate.now());
        assertThat(available).isEqualTo(30);
        List<MedicineBatch> fefo = batchRepository.findAvailableBatchesFefo(med.getId(), LocalDate.now());
        assertThat(fefo).hasSize(1);
        assertThat(fefo.get(0).getBatchNumber()).isEqualTo("VAL-01");
    }
}

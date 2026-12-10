package com.medicare;

import com.medicare.dto.OperationsDtos.DepartmentDto;
import com.medicare.dto.OperationsDtos.DepartmentRequest;
import com.medicare.dto.OperationsDtos.HospitalSettingsRequest;
import com.medicare.exception.BadRequestException;
import com.medicare.exception.ConflictException;
import com.medicare.service.HospitalSetupService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
class HospitalSetupUnitTest {

    @Autowired
    private HospitalSetupService setupService;

    @Test
    void rejectsMissingDepartmentServiceSettingsAndStaffRequests() {
        assertThatThrownBy(() -> setupService.createDepartment(null))
                .isInstanceOf(BadRequestException.class).hasMessageContaining("Department request");
        assertThatThrownBy(() -> setupService.updateDepartment(1L, null))
                .isInstanceOf(BadRequestException.class).hasMessageContaining("Department request");
        assertThatThrownBy(() -> setupService.createService(null))
                .isInstanceOf(BadRequestException.class).hasMessageContaining("Hospital service request");
        assertThatThrownBy(() -> setupService.updateService(1L, null))
                .isInstanceOf(BadRequestException.class).hasMessageContaining("Hospital service request");
        assertThatThrownBy(() -> setupService.updateSettings(null))
                .isInstanceOf(BadRequestException.class).hasMessageContaining("Hospital settings request");
        assertThatThrownBy(() -> setupService.createStaff(null))
                .isInstanceOf(BadRequestException.class).hasMessageContaining("Staff name");
    }

    @Test
    void rejectsOutOfBoundsTaxRateAndDuplicateDepartmentCodeOnUpdate() {
        assertThatThrownBy(() -> setupService.updateSettings(new HospitalSettingsRequest(
                "MediCare", null, null, null, null, null, null, null,
                new BigDecimal("105.00"), "₹")))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("tax rate");

        DepartmentDto d1 = setupService.createDepartment(new DepartmentRequest(
                "Oncology", "ONC", null, null, null, null, true));
        DepartmentDto d2 = setupService.createDepartment(new DepartmentRequest(
                "Radiology", "RAD", null, null, null, null, true));

        assertThatThrownBy(() -> setupService.updateDepartment(d2.id(), new DepartmentRequest(
                "Radiology", d1.code(), null, null, null, null, true)))
                .isInstanceOf(ConflictException.class)
                .hasMessageContaining("already exists");

        // Updating with its own existing code succeeds
        DepartmentDto updated = setupService.updateDepartment(d2.id(), new DepartmentRequest(
                "Radiology Updated", "RAD", null, null, null, null, true));
        assertThat(updated.name()).isEqualTo("Radiology Updated");
    }
}

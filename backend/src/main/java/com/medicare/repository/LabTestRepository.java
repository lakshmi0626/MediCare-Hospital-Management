package com.medicare.repository;

import com.medicare.entity.LabTest;
import com.medicare.entity.LabTestStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface LabTestRepository extends JpaRepository<LabTest, Long> {
    List<LabTest> findByPatientIdOrderByRequestedAtDesc(Long patientId);
    List<LabTest> findByDoctorIdOrderByRequestedAtDesc(Long doctorId);
    List<LabTest> findByStatusOrderByRequestedAtDesc(LabTestStatus status);
    List<LabTest> findAllByOrderByRequestedAtDesc();
    boolean existsByRequestCode(String requestCode);
    long countByStatus(LabTestStatus status);
}

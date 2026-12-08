package com.medicare.repository;

import com.medicare.entity.Prescription;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface PrescriptionRepository extends JpaRepository<Prescription, Long> {
    List<Prescription> findByPatientIdOrderByPrescriptionDateDescIdDesc(Long patientId);
    List<Prescription> findByDoctorIdOrderByPrescriptionDateDescIdDesc(Long doctorId);
    List<Prescription> findByDispensedFalseOrderByPrescriptionDateDesc();
    List<Prescription> findAllByOrderByCreatedAtDesc();
    boolean existsByPrescriptionCode(String prescriptionCode);
}

package com.medicare.repository;

import com.medicare.entity.VitalSigns;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface VitalSignsRepository extends JpaRepository<VitalSigns, Long> {
    List<VitalSigns> findByPatientIdOrderByRecordedAtDesc(Long patientId);
    List<VitalSigns> findByAppointmentIdOrderByRecordedAtDesc(Long appointmentId);
}

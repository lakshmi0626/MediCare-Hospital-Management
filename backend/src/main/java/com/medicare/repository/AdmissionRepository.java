package com.medicare.repository;

import com.medicare.entity.Admission;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface AdmissionRepository extends JpaRepository<Admission, Long> {
    List<Admission> findByStatusOrderByAdmissionDateDesc(String status);
    List<Admission> findByAssignedNurseIdAndStatusOrderByAdmissionDateDesc(Long nurseUserId, String status);
    List<Admission> findAllByOrderByAdmissionDateDesc();
    boolean existsByAdmissionCode(String admissionCode);
    boolean existsByWardNameIgnoreCaseAndBedNumberIgnoreCaseAndStatus(String wardName, String bedNumber, String status);
}

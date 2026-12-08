package com.medicare.repository;

import com.medicare.entity.Doctor;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface DoctorRepository extends JpaRepository<Doctor, Long> {
    Optional<Doctor> findByUserId(Long userId);
    Optional<Doctor> findByDoctorCode(String doctorCode);
    List<Doctor> findByDepartmentIdAndAvailableTrue(Long departmentId);
    List<Doctor> findByDepartmentId(Long departmentId);
    List<Doctor> findByAvailableTrueOrderByFullNameAsc();
    boolean existsByDoctorCode(String doctorCode);
}

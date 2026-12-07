package com.medicare.repository;

import com.medicare.entity.Patient;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface PatientRepository extends JpaRepository<Patient, Long> {
    Optional<Patient> findByPatientCode(String patientCode);
    Optional<Patient> findByUserId(Long userId);
    boolean existsByPatientCode(String patientCode);
    long countByRegistrationDate(LocalDate date);

    @Query("""
        SELECT p FROM Patient p
        WHERE (:search IS NULL OR :search = '' OR
               LOWER(p.fullName) LIKE LOWER(CONCAT('%', :search, '%')) OR
               LOWER(p.patientCode) LIKE LOWER(CONCAT('%', :search, '%')) OR
               LOWER(p.phone) LIKE LOWER(CONCAT('%', :search, '%')) OR
               LOWER(COALESCE(p.email, '')) LIKE LOWER(CONCAT('%', :search, '%')))
          AND (:bloodGroup IS NULL OR :bloodGroup = '' OR p.bloodGroup = :bloodGroup)
          AND (:gender IS NULL OR :gender = '' OR LOWER(p.gender) = LOWER(:gender))
        ORDER BY p.createdAt DESC
        """)
    List<Patient> searchPatients(
            @Param("search") String search,
            @Param("bloodGroup") String bloodGroup,
            @Param("gender") String gender
    );

    @Query("SELECT p FROM Patient p WHERE p.registrationDate BETWEEN :start AND :end ORDER BY p.registrationDate ASC")
    List<Patient> findByRegistrationDateBetween(@Param("start") LocalDate start, @Param("end") LocalDate end);
}

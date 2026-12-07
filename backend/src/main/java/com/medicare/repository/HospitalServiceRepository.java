package com.medicare.repository;

import com.medicare.entity.HospitalService;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface HospitalServiceRepository extends JpaRepository<HospitalService, Long> {
    List<HospitalService> findByActiveTrueOrderByNameAsc();
    Optional<HospitalService> findByCode(String code);
    boolean existsByCode(String code);
}

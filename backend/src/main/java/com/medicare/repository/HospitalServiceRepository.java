package com.medicare.repository;

import com.medicare.entity.HospitalService;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface HospitalServiceRepository extends JpaRepository<HospitalService, Long> {
    List<HospitalService> findByActiveTrueOrderByNameAsc();
    boolean existsByCode(String code);
}

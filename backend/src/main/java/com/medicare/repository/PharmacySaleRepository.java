package com.medicare.repository;

import com.medicare.entity.PharmacySale;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;

public interface PharmacySaleRepository extends JpaRepository<PharmacySale, Long> {
    List<PharmacySale> findAllByOrderBySaleDateDesc();

    @Query("SELECT s FROM PharmacySale s WHERE s.saleDate BETWEEN :start AND :end ORDER BY s.saleDate DESC")
    List<PharmacySale> findBySaleDateBetween(@Param("start") LocalDateTime start, @Param("end") LocalDateTime end);

    boolean existsBySaleCode(String saleCode);
}

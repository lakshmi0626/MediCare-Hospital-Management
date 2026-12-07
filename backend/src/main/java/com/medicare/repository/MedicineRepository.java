package com.medicare.repository;

import com.medicare.entity.Medicine;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface MedicineRepository extends JpaRepository<Medicine, Long> {
    @Query("""
        SELECT m FROM Medicine m
        WHERE (:search IS NULL OR :search = '' OR
               LOWER(m.name) LIKE LOWER(CONCAT('%', :search, '%')) OR
               LOWER(COALESCE(m.genericName, '')) LIKE LOWER(CONCAT('%', :search, '%')) OR
               LOWER(m.medicineCode) LIKE LOWER(CONCAT('%', :search, '%')))
          AND (:category IS NULL OR :category = '' OR LOWER(m.category) = LOWER(:category))
        ORDER BY m.name ASC
        """)
    List<Medicine> searchMedicines(@Param("search") String search, @Param("category") String category);
    boolean existsByMedicineCode(String medicineCode);
}

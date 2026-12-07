package com.medicare.repository;

import com.medicare.entity.MedicineBatch;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface MedicineBatchRepository extends JpaRepository<MedicineBatch, Long> {
    List<MedicineBatch> findByMedicineIdOrderByExpiryDateAsc(Long medicineId);

    @Query("""
        SELECT b FROM MedicineBatch b
        WHERE b.medicine.id = :medicineId
          AND b.quantityAvailable > 0
          AND b.expiryDate >= :today
        ORDER BY b.expiryDate ASC
        """)
    List<MedicineBatch> findAvailableBatchesFefo(@Param("medicineId") Long medicineId, @Param("today") LocalDate today);

    @Query("SELECT COALESCE(SUM(b.quantityAvailable), 0) FROM MedicineBatch b WHERE b.medicine.id = :medicineId AND b.expiryDate >= :today")
    int sumAvailableStock(@Param("medicineId") Long medicineId, @Param("today") LocalDate today);

    @Query("SELECT b FROM MedicineBatch b WHERE b.quantityAvailable > 0 AND b.expiryDate <= :cutoff ORDER BY b.expiryDate ASC")
    List<MedicineBatch> findExpiringSoon(@Param("cutoff") LocalDate cutoff);

    Optional<MedicineBatch> findByMedicineIdAndBatchNumber(Long medicineId, String batchNumber);
}

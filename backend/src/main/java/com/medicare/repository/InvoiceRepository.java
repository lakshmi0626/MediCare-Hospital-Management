package com.medicare.repository;

import com.medicare.entity.Invoice;
import com.medicare.entity.InvoiceStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public interface InvoiceRepository extends JpaRepository<Invoice, Long> {
    List<Invoice> findByPatientIdOrderByIssueDateDescIdDesc(Long patientId);
    List<Invoice> findAllByOrderByIssueDateDescIdDesc();
    List<Invoice> findByStatusOrderByIssueDateDesc(InvoiceStatus status);
    boolean existsByInvoiceNumber(String invoiceNumber);

    @Query("SELECT COALESCE(SUM(i.paidAmount), 0) FROM Invoice i")
    BigDecimal sumTotalPaidRevenue();

    @Query("SELECT COALESCE(SUM(i.outstandingBalance), 0) FROM Invoice i WHERE i.status IN (com.medicare.entity.InvoiceStatus.PENDING, com.medicare.entity.InvoiceStatus.PARTIALLY_PAID)")
    BigDecimal sumPendingBalances();

    @Query("SELECT i FROM Invoice i WHERE i.issueDate BETWEEN :start AND :end ORDER BY i.issueDate ASC")
    List<Invoice> findByIssueDateBetween(@Param("start") LocalDate start, @Param("end") LocalDate end);
}

package com.medicare.repository;

import com.medicare.entity.Payment;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface PaymentRepository extends JpaRepository<Payment, Long> {
    List<Payment> findByInvoiceIdOrderByPaidAtDesc(Long invoiceId);
    List<Payment> findByPatientIdOrderByPaidAtDesc(Long patientId);
    List<Payment> findAllByOrderByPaidAtDesc();
    boolean existsByPaymentReference(String paymentReference);
}

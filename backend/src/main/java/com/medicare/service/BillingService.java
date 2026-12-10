package com.medicare.service;

import com.medicare.dto.OperationsDtos.*;
import com.medicare.entity.*;
import com.medicare.exception.BadRequestException;
import com.medicare.exception.ForbiddenException;
import com.medicare.exception.ResourceNotFoundException;
import com.medicare.repository.*;
import com.medicare.security.UserPrincipal;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

@Service
public class BillingService {
    private final InvoiceRepository invoiceRepository;
    private final PaymentRepository paymentRepository;
    private final PatientRepository patientRepository;
    private final AppointmentRepository appointmentRepository;
    private final UserRepository userRepository;
    private final NotificationService notificationService;
    private final AuditService auditService;

    private final boolean paymentGatewayEnabled;
    private final String paymentGatewayProvider;
    private final String paymentGatewayKey;

    public BillingService(
            InvoiceRepository invoiceRepository,
            PaymentRepository paymentRepository,
            PatientRepository patientRepository,
            AppointmentRepository appointmentRepository,
            UserRepository userRepository,
            NotificationService notificationService,
            AuditService auditService,
            @Value("${medicare.payment-gateway.enabled:false}") boolean paymentGatewayEnabled,
            @Value("${medicare.payment-gateway.provider:NONE}") String paymentGatewayProvider,
            @Value("${medicare.payment-gateway.key-id:}") String paymentGatewayKey) {
        this.invoiceRepository = invoiceRepository;
        this.paymentRepository = paymentRepository;
        this.patientRepository = patientRepository;
        this.appointmentRepository = appointmentRepository;
        this.userRepository = userRepository;
        this.notificationService = notificationService;
        this.auditService = auditService;
        this.paymentGatewayEnabled = paymentGatewayEnabled;
        this.paymentGatewayProvider = paymentGatewayProvider;
        this.paymentGatewayKey = paymentGatewayKey;
    }

    public Map<String, Object> getGatewayStatus() {
        boolean ready = paymentGatewayEnabled && paymentGatewayKey != null && !paymentGatewayKey.isBlank();
        return Map.of(
                "onlineGatewayConfigured", ready,
                "provider", ready ? paymentGatewayProvider : "NONE",
                "message", ready
                        ? "Online payment gateway active (" + paymentGatewayProvider + ")"
                        : "Online payment gateway is not configured. Configure PAYMENT_GATEWAY_ENABLED, PAYMENT_GATEWAY_KEY, and PAYMENT_GATEWAY_SECRET to enable online checkout. Cash, Card POS, and UPI UTR desk recording are active."
        );
    }

    public List<InvoiceDto> listInvoices(Long patientId, String statusStr, UserPrincipal principal) {
        if (principal != null && principal.getRoleName() == RoleName.PATIENT) {
            Patient p = patientRepository.findByUserId(principal.getId())
                    .orElseThrow(() -> new ResourceNotFoundException("Patient profile not found"));
            return invoiceRepository.findByPatientIdOrderByIssueDateDescIdDesc(p.getId())
                    .stream().map(this::toInvoiceDto).toList();
        }
        if (patientId != null) {
            return invoiceRepository.findByPatientIdOrderByIssueDateDescIdDesc(patientId)
                    .stream().map(this::toInvoiceDto).toList();
        }
        if (statusStr != null && !statusStr.isBlank()) {
            InvoiceStatus st;
            try {
                st = InvoiceStatus.valueOf(statusStr.trim().toUpperCase());
            } catch (IllegalArgumentException e) {
                throw new BadRequestException("Invalid invoice status: " + statusStr);
            }
            return invoiceRepository.findByStatusOrderByIssueDateDesc(st)
                    .stream().map(this::toInvoiceDto).toList();
        }
        return invoiceRepository.findAllByOrderByIssueDateDescIdDesc()
                .stream().map(this::toInvoiceDto).toList();
    }

    public InvoiceDto getInvoice(Long id, UserPrincipal principal) {
        Invoice inv = findAndCheckAccess(id, principal);
        return toInvoiceDto(inv);
    }

    public Invoice findAndCheckAccess(Long invoiceId, UserPrincipal principal) {
        Invoice inv = invoiceRepository.findById(invoiceId)
                .orElseThrow(() -> new ResourceNotFoundException("Invoice not found"));
        if (principal != null && principal.getRoleName() == RoleName.PATIENT) {
            if (inv.getPatient().getUser() == null || !inv.getPatient().getUser().getId().equals(principal.getId())) {
                throw new ForbiddenException("Patients may only access their own invoices");
            }
        }
        return inv;
    }

    @Transactional
    public InvoiceDto createInvoice(InvoiceRequest req, UserPrincipal principal) {
        if (req == null) {
            throw new BadRequestException("Invoice request is required");
        }
        validateRequiredId(req.patientId(), "Patient ID");
        validateOptionalId(req.appointmentId(), "Appointment ID");
        if (req.items() == null || req.items().isEmpty()) {
            throw new BadRequestException("Invoice must contain at least one line item");
        }
        requirePositiveId(req.patientId(), "Patient ID");
        requireOptionalPositiveId(req.appointmentId(), "Appointment ID");
        Patient patient = patientRepository.findById(req.patientId())
                .orElseThrow(() -> new ResourceNotFoundException("Patient not found"));

        Invoice inv = new Invoice();
        inv.setInvoiceNumber(generateInvoiceNumber());
        inv.setPatient(patient);
        if (req.appointmentId() != null) {
            inv.setAppointment(appointmentRepository.findById(req.appointmentId())
                    .orElseThrow(() -> new ResourceNotFoundException("Appointment not found")));
        }
        if (principal != null) {
            userRepository.findById(principal.getId()).ifPresent(inv::setCreatedBy);
        }
        inv.setIssueDate(LocalDate.now());
        inv.setDueDate(req.dueDate() != null ? req.dueDate() : LocalDate.now().plusDays(7));
        inv.setNotes(req.notes());

        BigDecimal subtotal = BigDecimal.ZERO;
        for (InvoiceItemRequest ir : req.items()) {
            if (ir == null || ir.itemType() == null || ir.itemType().isBlank()
                    || ir.description() == null || ir.description().isBlank()
                    || ir.quantity() < 1 || ir.unitPrice() == null
                    || ir.unitPrice().compareTo(BigDecimal.ZERO) < 0) {
                throw new BadRequestException("Invoice line items require a type, description, positive quantity, and non-negative unit price");
            }
            BigDecimal lineTotal = ir.unitPrice().multiply(BigDecimal.valueOf(ir.quantity())).setScale(2, RoundingMode.HALF_UP);
            InvoiceItem item = new InvoiceItem();
            item.setInvoice(inv);
            item.setItemType(ir.itemType().trim().toUpperCase());
            item.setDescription(ir.description().trim());
            item.setQuantity(ir.quantity());
            item.setUnitPrice(ir.unitPrice().setScale(2, RoundingMode.HALF_UP));
            item.setLineTotal(lineTotal);
            inv.getItems().add(item);
            subtotal = subtotal.add(lineTotal);
        }

        BigDecimal discount = req.discountAmount() != null ? req.discountAmount().setScale(2, RoundingMode.HALF_UP) : BigDecimal.ZERO;
        if (discount.compareTo(BigDecimal.ZERO) < 0 || discount.compareTo(subtotal) > 0) {
            throw new BadRequestException("Discount must be between 0 and subtotal");
        }

        BigDecimal taxable = subtotal.subtract(discount);
        BigDecimal taxRate = req.taxRate() != null ? req.taxRate() : BigDecimal.ZERO;
        if (taxRate.compareTo(BigDecimal.ZERO) < 0) {
            throw new BadRequestException("Tax rate cannot be negative");
        }
        BigDecimal taxAmount = taxable.multiply(taxRate).divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP);
        BigDecimal total = taxable.add(taxAmount).setScale(2, RoundingMode.HALF_UP);

        inv.setSubtotal(subtotal.setScale(2, RoundingMode.HALF_UP));
        inv.setDiscountAmount(discount);
        inv.setTaxRate(taxRate);
        inv.setTaxAmount(taxAmount);
        inv.setTotalAmount(total);
        inv.setPaidAmount(BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP));
        inv.setOutstandingBalance(total);
        inv.setStatus(total.compareTo(BigDecimal.ZERO) == 0 ? InvoiceStatus.PAID : InvoiceStatus.PENDING);

        inv = invoiceRepository.save(inv);
        notificationService.notifyUser(patient.getUser(),
                "New Invoice Generated",
                "Invoice " + inv.getInvoiceNumber() + " for amount " + inv.getTotalAmount() + " has been generated.",
                "BILLING", "/billing");
        auditService.log("CREATE_INVOICE", "INVOICE", inv.getInvoiceNumber(),
                "Created invoice total=" + inv.getTotalAmount() + " for " + patient.getPatientCode());
        return toInvoiceDto(inv);
    }

    @Transactional
    public PaymentDto recordPayment(PaymentRequest req, UserPrincipal principal) {
        if (req == null) {
            throw new BadRequestException("Payment request is required");
        }
        if (req.invoiceId() == null) {
            throw new BadRequestException("Invoice is required");
        }
        if (req.invoiceId() <= 0) {
            throw new BadRequestException("A valid invoice ID is required");
        }
        Invoice inv = invoiceRepository.findById(req.invoiceId())
                .orElseThrow(() -> new ResourceNotFoundException("Invoice not found"));

        if (inv.getStatus() == InvoiceStatus.PAID) {
            throw new BadRequestException("Invoice is already fully paid");
        }
        if (inv.getStatus() == InvoiceStatus.REFUNDED) {
            throw new BadRequestException("Cannot record payment for a refunded invoice");
        }

        if (req.paymentMethod() == null || req.paymentMethod().isBlank()) {
            throw new BadRequestException("Payment method is required");
        }
        if (req.amount() == null) {
            throw new BadRequestException("Payment amount is required");
        }

        PaymentMethod method;
        try {
            method = PaymentMethod.valueOf(req.paymentMethod().trim().toUpperCase());
        } catch (IllegalArgumentException e) {
            throw new BadRequestException("Invalid payment method: " + req.paymentMethod());
        }

        if (method == PaymentMethod.ONLINE) {
            if (!paymentGatewayEnabled || paymentGatewayKey == null || paymentGatewayKey.isBlank()) {
                throw new BadRequestException(
                        "Online payment gateway is not configured. Configure PAYMENT_GATEWAY_ENABLED=true and gateway credentials, or use CASH, CARD, or UPI.");
            }
            if (req.transactionReference() == null || req.transactionReference().isBlank()) {
                throw new BadRequestException("Verified gateway transaction reference is required for ONLINE payments");
            }
        }

        BigDecimal amount = req.amount().setScale(2, RoundingMode.HALF_UP);
        if (amount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new BadRequestException("Payment amount must be greater than zero");
        }
        if (amount.compareTo(inv.getOutstandingBalance()) > 0) {
            throw new BadRequestException("Payment amount (" + amount + ") exceeds outstanding balance (" + inv.getOutstandingBalance() + ")");
        }

        Payment payment = new Payment();
        payment.setPaymentReference(generatePaymentReference());
        payment.setInvoice(inv);
        payment.setPatient(inv.getPatient());
        if (principal != null) {
            userRepository.findById(principal.getId()).ifPresent(payment::setReceivedBy);
        }
        payment.setAmount(amount);
        payment.setPaymentMethod(method);
        payment.setTransactionReference(req.transactionReference());
        payment.setStatus(PaymentStatus.PAID);
        payment.setNotes(req.notes());
        payment.setPaidAt(LocalDateTime.now());
        payment = paymentRepository.save(payment);

        BigDecimal newPaid = inv.getPaidAmount().add(amount).setScale(2, RoundingMode.HALF_UP);
        BigDecimal newOutstanding = inv.getTotalAmount().subtract(newPaid).setScale(2, RoundingMode.HALF_UP);
        inv.setPaidAmount(newPaid);
        inv.setOutstandingBalance(newOutstanding);
        inv.setStatus(newOutstanding.compareTo(BigDecimal.ZERO) == 0 ? InvoiceStatus.PAID : InvoiceStatus.PARTIALLY_PAID);
        invoiceRepository.save(inv);

        notificationService.notifyUser(inv.getPatient().getUser(),
                "Payment Recorded",
                "Payment of " + amount + " via " + method + " recorded for invoice " + inv.getInvoiceNumber() + ".",
                "BILLING", "/billing");
        auditService.log("RECORD_PAYMENT", "PAYMENT", payment.getPaymentReference(),
                "Recorded " + amount + " via " + method + " for " + inv.getInvoiceNumber());
        return toPaymentDto(payment);
    }

    @Transactional
    public InvoiceDto refundInvoice(Long invoiceId) {
        Invoice inv = invoiceRepository.findById(invoiceId)
                .orElseThrow(() -> new ResourceNotFoundException("Invoice not found"));
        if (inv.getStatus() == InvoiceStatus.REFUNDED) {
            throw new BadRequestException("Invoice has already been refunded");
        }
        if (inv.getPaidAmount().compareTo(BigDecimal.ZERO) <= 0) {
            throw new BadRequestException("Cannot refund an invoice with no recorded payments");
        }
        inv.setStatus(InvoiceStatus.REFUNDED);
        inv.setOutstandingBalance(BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP));
        List<Payment> payments = paymentRepository.findByInvoiceIdOrderByPaidAtDesc(invoiceId);
        payments.forEach(p -> p.setStatus(PaymentStatus.REFUNDED));
        paymentRepository.saveAll(payments);
        inv = invoiceRepository.save(inv);
        notificationService.notifyUser(inv.getPatient().getUser(),
                "Invoice Refunded",
                "Invoice " + inv.getInvoiceNumber() + " has been marked as refunded.",
                "BILLING", "/billing");
        auditService.log("REFUND_INVOICE", "INVOICE", inv.getInvoiceNumber(), "Marked invoice refunded");
        return toInvoiceDto(inv);
    }

    public List<PaymentDto> listPayments(Long patientId, Long invoiceId, UserPrincipal principal) {
        if (principal != null && principal.getRoleName() == RoleName.PATIENT) {
            Patient p = patientRepository.findByUserId(principal.getId())
                    .orElseThrow(() -> new ResourceNotFoundException("Patient profile not found"));
            return paymentRepository.findByPatientIdOrderByPaidAtDesc(p.getId())
                    .stream().map(this::toPaymentDto).toList();
        }
        if (invoiceId != null) {
            return paymentRepository.findByInvoiceIdOrderByPaidAtDesc(invoiceId)
                    .stream().map(this::toPaymentDto).toList();
        }
        if (patientId != null) {
            return paymentRepository.findByPatientIdOrderByPaidAtDesc(patientId)
                    .stream().map(this::toPaymentDto).toList();
        }
        return paymentRepository.findAllByOrderByPaidAtDesc()
                .stream().map(this::toPaymentDto).toList();
    }


    private void requirePositiveId(Long id, String fieldName) {
        if (id == null || id <= 0) throw new BadRequestException(fieldName + " must be a positive integer");
    }

    private void requireOptionalPositiveId(Long id, String fieldName) {
=======
    private void validateRequiredId(Long id, String fieldName) {
        if (id == null || id <= 0) throw new BadRequestException(fieldName + " must be a positive integer");
    }

    private void validateOptionalId(Long id, String fieldName) {

        if (id != null && id <= 0) throw new BadRequestException(fieldName + " must be a positive integer");
    }

    private String generateInvoiceNumber() {
        int year = LocalDate.now().getYear();
        long seq = invoiceRepository.count() + 1;
        String code;
        do {
            code = String.format("INV-%d-%04d", year, seq++);
        } while (invoiceRepository.existsByInvoiceNumber(code));
        return code;
    }

    private String generatePaymentReference() {
        int year = LocalDate.now().getYear();
        long seq = paymentRepository.count() + 1;
        String ref;
        do {
            ref = String.format("PAY-%d-%05d", year, seq++);
        } while (paymentRepository.existsByPaymentReference(ref));
        return ref;
    }

    public InvoiceDto toInvoiceDto(Invoice i) {
        List<InvoiceItemDto> items = i.getItems().stream()
                .map(it -> new InvoiceItemDto(it.getId(), it.getItemType(), it.getDescription(), it.getQuantity(), it.getUnitPrice(), it.getLineTotal()))
                .toList();
        return new InvoiceDto(
                i.getId(), i.getInvoiceNumber(),
                i.getPatient().getId(), i.getPatient().getPatientCode(), i.getPatient().getFullName(), i.getPatient().getPhone(),
                i.getAppointment() != null ? i.getAppointment().getId() : null,
                i.getIssueDate(), i.getDueDate(), i.getSubtotal(), i.getDiscountAmount(),
                i.getTaxRate(), i.getTaxAmount(), i.getTotalAmount(), i.getPaidAmount(),
                i.getOutstandingBalance(), i.getStatus().name(), i.getNotes(), items
        );
    }

    private PaymentDto toPaymentDto(Payment p) {
        return new PaymentDto(
                p.getId(), p.getPaymentReference(), p.getInvoice().getId(), p.getInvoice().getInvoiceNumber(),
                p.getPatient().getId(), p.getPatient().getFullName(), p.getAmount(),
                p.getPaymentMethod().name(), p.getTransactionReference(), p.getStatus().name(),
                p.getNotes(), p.getPaidAt()
        );
    }
}

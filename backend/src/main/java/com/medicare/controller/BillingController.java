package com.medicare.controller;

import com.medicare.dto.OperationsDtos.*;
import com.medicare.entity.Invoice;
import com.medicare.security.UserPrincipal;
import com.medicare.service.BillingService;
import com.medicare.service.HospitalSetupService;
import com.medicare.service.PdfService;
import jakarta.validation.Valid;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/billing")
public class BillingController {
    private final BillingService billingService;
    private final PdfService pdfService;
    private final HospitalSetupService setupService;

    public BillingController(BillingService billingService, PdfService pdfService, HospitalSetupService setupService) {
        this.billingService = billingService;
        this.pdfService = pdfService;
        this.setupService = setupService;
    }

    @GetMapping("/gateway-status")
    public ResponseEntity<Map<String, Object>> gatewayStatus() {
        return ResponseEntity.ok(billingService.getGatewayStatus());
    }

    @GetMapping("/invoices")
    @PreAuthorize("hasAnyRole('ADMIN', 'RECEPTIONIST', 'PHARMACIST', 'PATIENT')")
    public ResponseEntity<List<InvoiceDto>> listInvoices(
            @RequestParam(required = false) Long patientId,
            @RequestParam(required = false) String status,
            @AuthenticationPrincipal UserPrincipal principal) {
        return ResponseEntity.ok(billingService.listInvoices(patientId, status, principal));
    }

    @GetMapping("/invoices/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'RECEPTIONIST', 'PHARMACIST', 'PATIENT')")
    public ResponseEntity<InvoiceDto> getInvoice(
            @PathVariable Long id,
            @AuthenticationPrincipal UserPrincipal principal) {
        return ResponseEntity.ok(billingService.getInvoice(id, principal));
    }

    @PostMapping("/invoices")
    @PreAuthorize("hasAnyRole('ADMIN', 'RECEPTIONIST', 'PHARMACIST')")
    public ResponseEntity<InvoiceDto> createInvoice(
            @Valid @RequestBody InvoiceRequest request,
            @AuthenticationPrincipal UserPrincipal principal) {
        return ResponseEntity.status(HttpStatus.CREATED).body(billingService.createInvoice(request, principal));
    }

    @PostMapping("/invoices/{id}/refund")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<InvoiceDto> refundInvoice(@PathVariable Long id) {
        return ResponseEntity.ok(billingService.refundInvoice(id));
    }

    @GetMapping("/invoices/{id}/pdf")
    @PreAuthorize("hasAnyRole('ADMIN', 'RECEPTIONIST', 'PHARMACIST', 'PATIENT')")
    public ResponseEntity<byte[]> downloadInvoicePdf(
            @PathVariable Long id,
            @AuthenticationPrincipal UserPrincipal principal) {
        Invoice inv = billingService.findAndCheckAccess(id, principal);
        byte[] pdf = pdfService.generateInvoicePdf(inv, setupService.getSettings());
        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_PDF)
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + inv.getInvoiceNumber() + ".pdf\"")
                .body(pdf);
    }

    @GetMapping("/payments")
    @PreAuthorize("hasAnyRole('ADMIN', 'RECEPTIONIST', 'PHARMACIST', 'PATIENT')")
    public ResponseEntity<List<PaymentDto>> listPayments(
            @RequestParam(required = false) Long patientId,
            @RequestParam(required = false) Long invoiceId,
            @AuthenticationPrincipal UserPrincipal principal) {
        return ResponseEntity.ok(billingService.listPayments(patientId, invoiceId, principal));
    }

    @PostMapping("/payments")
    @PreAuthorize("hasAnyRole('ADMIN', 'RECEPTIONIST', 'PHARMACIST')")
    public ResponseEntity<PaymentDto> recordPayment(
            @Valid @RequestBody PaymentRequest request,
            @AuthenticationPrincipal UserPrincipal principal) {
        return ResponseEntity.status(HttpStatus.CREATED).body(billingService.recordPayment(request, principal));
    }
}

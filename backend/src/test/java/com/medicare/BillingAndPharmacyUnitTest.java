package com.medicare;

import com.medicare.dto.OperationsDtos.InvoiceDto;
import com.medicare.dto.OperationsDtos.InvoiceItemRequest;
import com.medicare.dto.OperationsDtos.InvoiceRequest;
import com.medicare.dto.OperationsDtos.MedicineBatchRequest;
import com.medicare.dto.OperationsDtos.PaymentRequest;
import com.medicare.dto.OperationsDtos.PharmacySaleItemRequest;
import com.medicare.dto.OperationsDtos.PharmacySaleRequest;
import com.medicare.exception.BadRequestException;
import com.medicare.service.BillingService;
import com.medicare.service.PharmacyService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
class BillingAndPharmacyUnitTest {

    @Autowired
    private BillingService billingService;

    @Autowired
    private PharmacyService pharmacyService;

    @Test
    void pharmacyRejectsNonPositiveMedicineAndPatientIds() {
        assertThatThrownBy(() -> pharmacyService.addBatch(new MedicineBatchRequest(
                0L, "BATCH-ID-TEST", LocalDate.now().plusDays(10), 5,
                new BigDecimal("2.00"), new BigDecimal("3.00"), "Supplier", LocalDate.now())))
                .isInstanceOf(BadRequestException.class).hasMessageContaining("valid medicine ID");
        assertThatThrownBy(() -> pharmacyService.createSale(new PharmacySaleRequest(
                0L, null, "Customer", BigDecimal.ZERO, BigDecimal.ZERO, "CASH",
                List.of(new PharmacySaleItemRequest(1L, null, 1))), null))
                .isInstanceOf(BadRequestException.class).hasMessageContaining("Patient ID");
    }

    @Test

    void pharmacyRejectsNullMutationRequestsWithControlledErrors() {
        assertThatThrownBy(() -> pharmacyService.createMedicine(null))
                .isInstanceOf(BadRequestException.class).hasMessageContaining("Medicine request is required");
        assertThatThrownBy(() -> pharmacyService.updateMedicine(1L, null))
                .isInstanceOf(BadRequestException.class).hasMessageContaining("Medicine request is required");
        assertThatThrownBy(() -> pharmacyService.addBatch(null))
                .isInstanceOf(BadRequestException.class).hasMessageContaining("Medicine batch request is required");
        assertThatThrownBy(() -> pharmacyService.adjustStock(null))
                .isInstanceOf(BadRequestException.class).hasMessageContaining("Stock adjustment");
        assertThatThrownBy(() -> pharmacyService.createSale(null, null))
                .isInstanceOf(BadRequestException.class).hasMessageContaining("Pharmacy sale request is required");
    }

    @Test
    void rejectsNullInvoiceAndPaymentRequestsWithControlledErrors() {
        assertThatThrownBy(() -> billingService.createInvoice(null, null))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("Invoice request is required");
        assertThatThrownBy(() -> billingService.recordPayment(null, null))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("Payment request is required");
        assertThatThrownBy(() -> billingService.recordPayment(
                new PaymentRequest(null, BigDecimal.ONE, "CASH", null, null), null))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("Invoice is required");

    }

    @Test
    void billingRejectsNonPositivePatientAppointmentAndInvoiceIds() {
        InvoiceRequest invalidPatient = new InvoiceRequest(
                0L, null, null, BigDecimal.ZERO, BigDecimal.ZERO, "Invalid patient",
                List.of(new InvoiceItemRequest("CONSULTATION", "Visit", 1, BigDecimal.ONE)));
        assertThatThrownBy(() -> billingService.createInvoice(invalidPatient, null))
                .isInstanceOf(BadRequestException.class).hasMessageContaining("Patient ID");
        InvoiceRequest invalidAppointment = new InvoiceRequest(
                1L, -1L, null, BigDecimal.ZERO, BigDecimal.ZERO, "Invalid appointment",
                List.of(new InvoiceItemRequest("CONSULTATION", "Visit", 1, BigDecimal.ONE)));
        assertThatThrownBy(() -> billingService.createInvoice(invalidAppointment, null))
                .isInstanceOf(BadRequestException.class).hasMessageContaining("Appointment ID");
        assertThatThrownBy(() -> billingService.recordPayment(
                new PaymentRequest(0L, BigDecimal.ONE, "CASH", null, null), null))
                .isInstanceOf(BadRequestException.class).hasMessageContaining("invoice ID");
    }

    @Test
    void billingGuardsInvalidStatusFiltersZeroPaymentsAndDuplicateRefunds() {
        assertThatThrownBy(() -> billingService.listInvoices(null, "NOT_A_STATUS", null))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("Invalid invoice status");

        InvoiceDto inv = billingService.createInvoice(new InvoiceRequest(
                1L, null, null, BigDecimal.ZERO, BigDecimal.ZERO, "Test billing",
                List.of(new InvoiceItemRequest("CONSULTATION", "Follow-up", 1, new BigDecimal("500.00")))
        ), null);
        assertThat(inv.invoiceNumber()).startsWith("INV-");

        // Cannot refund an unpaid invoice
        assertThatThrownBy(() -> billingService.refundInvoice(inv.id()))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("no recorded payments");

        assertThatThrownBy(() -> billingService.recordPayment(
                new PaymentRequest(inv.id(), null, "CASH", null, null), null))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("amount is required");

        assertThatThrownBy(() -> billingService.recordPayment(
                new PaymentRequest(inv.id(), BigDecimal.ONE, "   ", null, null), null))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("method is required");

        // Zero or negative payment rejected
        assertThatThrownBy(() -> billingService.recordPayment(
                new PaymentRequest(inv.id(), BigDecimal.ZERO, "CASH", null, null), null))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("greater than zero");

        // Record valid payment then refund once; second refund fails
        billingService.recordPayment(
                new PaymentRequest(inv.id(), new BigDecimal("500.00"), "CASH", null, null), null);
        InvoiceDto refunded = billingService.refundInvoice(inv.id());
        assertThat(refunded.status()).isEqualTo("REFUNDED");

        assertThatThrownBy(() -> billingService.refundInvoice(inv.id()))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("already been refunded");
    }

    @Test
    void pharmacyRejectsExpiredBatchesAndInvalidSaleDiscountOrTax() {
        assertThatThrownBy(() -> pharmacyService.addBatch(new MedicineBatchRequest(
                1L, "EXP-BATCH-99", LocalDate.now().minusDays(2), 10,
                new BigDecimal("5.00"), new BigDecimal("10.00"), "Test Supplier", LocalDate.now().minusMonths(6))))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("expired");

        assertThatThrownBy(() -> pharmacyService.createSale(new PharmacySaleRequest(
                null, null, "Walk-in", new BigDecimal("-5.00"), BigDecimal.ZERO, "CASH",
                List.of(new PharmacySaleItemRequest(1L, null, 1))), null))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("Discount");

        assertThatThrownBy(() -> pharmacyService.createSale(new PharmacySaleRequest(
                null, null, "Walk-in", BigDecimal.ZERO, new BigDecimal("-1.00"), "CASH",
                List.of(new PharmacySaleItemRequest(1L, null, 1))), null))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("Tax");
    }
    @Test
    void invoiceCreationRejectsInvalidPatientAndUnknownAppointmentReferences() {
        var item = List.of(new InvoiceItemRequest("CONSULTATION", "Visit", 1, new BigDecimal("100.00")));
        assertThatThrownBy(() -> billingService.createInvoice(
                new InvoiceRequest(0L, null, null, BigDecimal.ZERO, BigDecimal.ZERO, null, item), null))
                .isInstanceOf(BadRequestException.class).hasMessageContaining("Patient ID");
        assertThatThrownBy(() -> billingService.createInvoice(
                new InvoiceRequest(1L, 0L, null, BigDecimal.ZERO, BigDecimal.ZERO, null, item), null))
                .isInstanceOf(BadRequestException.class).hasMessageContaining("Appointment ID");
        assertThatThrownBy(() -> billingService.createInvoice(
                new InvoiceRequest(1L, 999999L, null, BigDecimal.ZERO, BigDecimal.ZERO, null, item), null))
                .isInstanceOf(com.medicare.exception.ResourceNotFoundException.class)
                .hasMessageContaining("Appointment");
    }

    @Test
    void rejectsMalformedInvoiceLineItemsBeforeCalculatingTotals() {
        InvoiceRequest blankDescription = new InvoiceRequest(
                1L, null, null, BigDecimal.ZERO, BigDecimal.ZERO, "Invalid line",
                List.of(new InvoiceItemRequest("CONSULTATION", "   ", 1, new BigDecimal("10.00"))));
        assertThatThrownBy(() -> billingService.createInvoice(blankDescription, null))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("Invoice line items");

        InvoiceRequest zeroQuantity = new InvoiceRequest(
                1L, null, null, BigDecimal.ZERO, BigDecimal.ZERO, "Invalid quantity",
                List.of(new InvoiceItemRequest("CONSULTATION", "Visit", 0, new BigDecimal("10.00"))));
        assertThatThrownBy(() -> billingService.createInvoice(zeroQuantity, null))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("Invoice line items");
    }

}

package com.medicare.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

public class OperationsDtos {
    public record DepartmentRequest(
            @NotBlank String name,
            @NotBlank String code,
            String description,
            String headDoctorName,
            String location,
            String phone,
            Boolean active
    ) {}

    public record DepartmentDto(
            Long id,
            String name,
            String code,
            String description,
            String headDoctorName,
            String location,
            String phone,
            boolean active
    ) {}

    public record HospitalServiceRequest(
            @NotBlank String code,
            @NotBlank String name,
            @NotBlank String category,
            Long departmentId,
            @NotNull @DecimalMin("0.00") BigDecimal unitPrice,
            String description,
            Boolean active
    ) {}

    public record HospitalServiceDto(
            Long id,
            String code,
            String name,
            String category,
            Long departmentId,
            String departmentName,
            BigDecimal unitPrice,
            String description,
            boolean active
    ) {}

    public record HospitalSettingsRequest(
            @NotBlank String hospitalName,
            String tagline,
            String address,
            String phone,
            String email,
            String website,
            String registrationNumber,
            String gstNumber,
            @NotNull BigDecimal defaultTaxRate,
            @NotBlank String currencySymbol
    ) {}

    public record StaffRequest(
            @NotBlank String fullName,
            @NotBlank String designation,
            @NotBlank String staffRole,
            Long departmentId,
            @NotBlank String phone,
            String email,
            String shift,
            LocalDate joinDate,
            Boolean active,
            String username,
            String password
    ) {}

    public record StaffDto(
            Long id,
            String staffCode,
            Long userId,
            Long departmentId,
            String departmentName,
            String fullName,
            String designation,
            String staffRole,
            String phone,
            String email,
            String shift,
            LocalDate joinDate,
            boolean active
    ) {}

    public record MedicineRequest(
            @NotBlank String name,
            String genericName,
            @NotBlank String category,
            String manufacturer,
            @NotBlank String unit,
            @Min(0) int reorderLevel,
            @NotNull @DecimalMin("0.00") BigDecimal unitPrice,
            String description,
            Boolean active
    ) {}

    public record MedicineBatchRequest(
            @NotNull Long medicineId,
            @NotBlank String batchNumber,
            @NotNull LocalDate expiryDate,
            @Min(1) int quantityReceived,
            @NotNull @DecimalMin("0.00") BigDecimal purchasePrice,
            @NotNull @DecimalMin("0.00") BigDecimal sellingPrice,
            String supplierName,
            LocalDate purchaseDate
    ) {}

    public record StockAdjustmentRequest(
            @NotNull Long batchId,
            int adjustmentDelta,
            String reason
    ) {}

    public record MedicineDto(
            Long id,
            String medicineCode,
            String name,
            String genericName,
            String category,
            String manufacturer,
            String unit,
            int reorderLevel,
            BigDecimal unitPrice,
            String description,
            boolean active,
            int availableStock,
            boolean lowStock
    ) {}

    public record MedicineBatchDto(
            Long id,
            Long medicineId,
            String medicineName,
            String batchNumber,
            LocalDate expiryDate,
            int quantityReceived,
            int quantityAvailable,
            BigDecimal purchasePrice,
            BigDecimal sellingPrice,
            String supplierName,
            LocalDate purchaseDate,
            boolean expiringSoon,
            boolean expired
    ) {}

    public record PharmacySaleItemRequest(
            @NotNull Long medicineId,
            Long batchId,
            @Min(1) int quantity
    ) {}

    public record PharmacySaleRequest(
            Long patientId,
            Long prescriptionId,
            String customerName,
            BigDecimal discount,
            BigDecimal tax,
            @NotBlank String paymentMethod,
            @NotNull List<PharmacySaleItemRequest> items
    ) {}

    public record PharmacySaleItemDto(
            Long id,
            Long medicineId,
            String medicineName,
            Long batchId,
            String batchNumber,
            int quantity,
            BigDecimal unitPrice,
            BigDecimal lineTotal
    ) {}

    public record PharmacySaleDto(
            Long id,
            String saleCode,
            Long patientId,
            String patientName,
            Long prescriptionId,
            String customerName,
            BigDecimal subtotal,
            BigDecimal discount,
            BigDecimal tax,
            BigDecimal totalAmount,
            String paymentMethod,
            LocalDateTime saleDate,
            List<PharmacySaleItemDto> items
    ) {}

    public record LabTestCatalogRequest(
            @NotBlank String testCode,
            @NotBlank String name,
            @NotBlank String category,
            @NotBlank String sampleType,
            String normalRange,
            String unit,
            @NotNull @DecimalMin("0.00") BigDecimal fee,
            int turnaroundHours,
            Boolean active
    ) {}

    public record LabTestRequest(
            @NotNull Long patientId,
            Long doctorId,
            Long appointmentId,
            Long catalogTestId,
            String testName,
            String category,
            Long assignedTechUserId,
            String priority,
            String clinicalNotes
    ) {}

    public record LabResultRequest(
            @NotBlank String resultValue,
            String referenceRange,
            String unit,
            String interpretation,
            String remarks
    ) {}

    public record LabResultDto(
            Long id,
            String resultValue,
            String referenceRange,
            String unit,
            String interpretation,
            String remarks,
            String reportFileName,
            String enteredByName,
            LocalDateTime completedAt
    ) {}

    public record LabTestDto(
            Long id,
            String requestCode,
            Long patientId,
            String patientCode,
            String patientName,
            Long doctorId,
            String doctorName,
            Long appointmentId,
            Long catalogTestId,
            String testName,
            String category,
            Long assignedTechUserId,
            String assignedTechName,
            String status,
            String priority,
            LocalDateTime sampleCollectedAt,
            String sampleId,
            String clinicalNotes,
            LocalDateTime requestedAt,
            LabResultDto result
    ) {}

    public record InvoiceItemRequest(
            @NotBlank String itemType,
            @NotBlank String description,
            @Min(1) int quantity,
            @NotNull @DecimalMin("0.00") BigDecimal unitPrice
    ) {}

    public record InvoiceRequest(
            @NotNull Long patientId,
            Long appointmentId,
            LocalDate dueDate,
            BigDecimal discountAmount,
            BigDecimal taxRate,
            String notes,
            @NotNull List<InvoiceItemRequest> items
    ) {}

    public record InvoiceItemDto(
            Long id,
            String itemType,
            String description,
            int quantity,
            BigDecimal unitPrice,
            BigDecimal lineTotal
    ) {}

    public record InvoiceDto(
            Long id,
            String invoiceNumber,
            Long patientId,
            String patientCode,
            String patientName,
            String patientPhone,
            Long appointmentId,
            LocalDate issueDate,
            LocalDate dueDate,
            BigDecimal subtotal,
            BigDecimal discountAmount,
            BigDecimal taxRate,
            BigDecimal taxAmount,
            BigDecimal totalAmount,
            BigDecimal paidAmount,
            BigDecimal outstandingBalance,
            String status,
            String notes,
            List<InvoiceItemDto> items
    ) {}

    public record PaymentRequest(
            @NotNull Long invoiceId,
            @NotNull @DecimalMin("0.01") BigDecimal amount,
            @NotBlank String paymentMethod,
            String transactionReference,
            String notes
    ) {}

    public record PaymentDto(
            Long id,
            String paymentReference,
            Long invoiceId,
            String invoiceNumber,
            Long patientId,
            String patientName,
            BigDecimal amount,
            String paymentMethod,
            String transactionReference,
            String status,
            String notes,
            LocalDateTime paidAt
    ) {}

    public record PatientDocumentDto(
            Long id,
            Long patientId,
            String title,
            String documentType,
            String fileName,
            String contentType,
            long fileSizeBytes,
            String notes,
            String uploadedByName,
            LocalDateTime uploadedAt
    ) {}

    public record NotificationDto(
            Long id,
            String title,
            String message,
            String type,
            boolean readFlag,
            String linkPath,
            LocalDateTime createdAt
    ) {}
}

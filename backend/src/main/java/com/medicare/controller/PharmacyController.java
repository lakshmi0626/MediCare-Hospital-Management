package com.medicare.controller;

import com.medicare.dto.OperationsDtos.*;
import com.medicare.security.UserPrincipal;
import com.medicare.service.PharmacyService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/pharmacy")
public class PharmacyController {
    private final PharmacyService pharmacyService;

    public PharmacyController(PharmacyService pharmacyService) {
        this.pharmacyService = pharmacyService;
    }

    @GetMapping("/medicines")
    @PreAuthorize("hasAnyRole('ADMIN', 'PHARMACIST', 'DOCTOR', 'NURSE', 'RECEPTIONIST')")
    public ResponseEntity<List<MedicineDto>> listMedicines(
            @RequestParam(required = false) String search,
            @RequestParam(required = false) String category) {
        return ResponseEntity.ok(pharmacyService.listMedicines(search, category));
    }

    @PostMapping("/medicines")
    @PreAuthorize("hasAnyRole('ADMIN', 'PHARMACIST')")
    public ResponseEntity<MedicineDto> createMedicine(@Valid @RequestBody MedicineRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(pharmacyService.createMedicine(request));
    }

    @PutMapping("/medicines/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'PHARMACIST')")
    public ResponseEntity<MedicineDto> updateMedicine(@PathVariable Long id, @Valid @RequestBody MedicineRequest request) {
        return ResponseEntity.ok(pharmacyService.updateMedicine(id, request));
    }

    @GetMapping("/batches")
    @PreAuthorize("hasAnyRole('ADMIN', 'PHARMACIST')")
    public ResponseEntity<List<MedicineBatchDto>> listBatches(@RequestParam(required = false) Long medicineId) {
        return ResponseEntity.ok(pharmacyService.listBatches(medicineId));
    }

    @PostMapping("/batches")
    @PreAuthorize("hasAnyRole('ADMIN', 'PHARMACIST')")
    public ResponseEntity<MedicineBatchDto> addBatch(@Valid @RequestBody MedicineBatchRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(pharmacyService.addBatch(request));
    }

    @PostMapping("/stock-adjust")
    @PreAuthorize("hasAnyRole('ADMIN', 'PHARMACIST')")
    public ResponseEntity<MedicineBatchDto> adjustStock(@Valid @RequestBody StockAdjustmentRequest request) {
        return ResponseEntity.ok(pharmacyService.adjustStock(request));
    }

    @GetMapping("/alerts")
    @PreAuthorize("hasAnyRole('ADMIN', 'PHARMACIST')")
    public ResponseEntity<Map<String, Object>> getAlerts() {
        return ResponseEntity.ok(pharmacyService.getAlerts());
    }

    @GetMapping("/sales")
    @PreAuthorize("hasAnyRole('ADMIN', 'PHARMACIST')")
    public ResponseEntity<List<PharmacySaleDto>> listSales() {
        return ResponseEntity.ok(pharmacyService.listSales());
    }

    @PostMapping("/sales")
    @PreAuthorize("hasAnyRole('ADMIN', 'PHARMACIST')")
    public ResponseEntity<PharmacySaleDto> createSale(
            @Valid @RequestBody PharmacySaleRequest request,
            @AuthenticationPrincipal UserPrincipal principal) {
        return ResponseEntity.status(HttpStatus.CREATED).body(pharmacyService.createSale(request, principal));
    }
}

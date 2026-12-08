package com.medicare.controller;

import com.medicare.dto.AuthDtos.*;
import com.medicare.dto.OperationsDtos.*;
import com.medicare.entity.AuditLog;
import com.medicare.entity.HospitalSettings;
import com.medicare.exception.BadRequestException;
import com.medicare.repository.AuditLogRepository;
import com.medicare.service.AuthService;
import com.medicare.service.HospitalSetupService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api")
public class AdminController {
    private final AuthService authService;
    private final HospitalSetupService setupService;
    private final AuditLogRepository auditLogRepository;

    public AdminController(AuthService authService, HospitalSetupService setupService, AuditLogRepository auditLogRepository) {
        this.authService = authService;
        this.setupService = setupService;
        this.auditLogRepository = auditLogRepository;
    }

    // --- Users & Roles (ADMIN only) ---
    @GetMapping("/admin/users")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<List<UserSummaryDto>> listUsers() {
        return ResponseEntity.ok(authService.listAllUsers());
    }

    @PostMapping("/admin/users")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<UserSummaryDto> createUser(@Valid @RequestBody CreateUserRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(authService.createUser(request));
    }

    @PatchMapping("/admin/users/{id}/status")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<UserSummaryDto> toggleStatus(@PathVariable Long id, @RequestBody Map<String, Boolean> body) {
        if (body == null || body.get("active") == null) {
            throw new BadRequestException("Field 'active' is required");
        }
        return ResponseEntity.ok(authService.toggleUserStatus(id, body.get("active")));
    }

    @PatchMapping("/admin/users/{id}/role")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<UserSummaryDto> updateRole(@PathVariable Long id, @RequestBody Map<String, String> body) {
        String role = body != null ? body.get("role") : null;
        if (role == null || role.isBlank()) {
            throw new BadRequestException("Field 'role' is required");
        }
        return ResponseEntity.ok(authService.updateUserRole(id, role));
    }

    @GetMapping("/admin/audit-logs")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<List<AuditLog>> listAuditLogs() {
        return ResponseEntity.ok(auditLogRepository.findTop100ByOrderByCreatedAtDesc());
    }

    // --- Departments ---
    @GetMapping("/departments")
    public ResponseEntity<List<DepartmentDto>> listDepartments(@RequestParam(defaultValue = "false") boolean activeOnly) {
        return ResponseEntity.ok(setupService.listDepartments(activeOnly));
    }

    @PostMapping("/departments")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<DepartmentDto> createDepartment(@Valid @RequestBody DepartmentRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(setupService.createDepartment(request));
    }

    @PutMapping("/departments/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<DepartmentDto> updateDepartment(@PathVariable Long id, @Valid @RequestBody DepartmentRequest request) {
        return ResponseEntity.ok(setupService.updateDepartment(id, request));
    }

    // --- Hospital Services ---
    @GetMapping("/hospital-services")
    public ResponseEntity<List<HospitalServiceDto>> listServices() {
        return ResponseEntity.ok(setupService.listServices());
    }

    @PostMapping("/hospital-services")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<HospitalServiceDto> createService(@Valid @RequestBody HospitalServiceRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(setupService.createService(request));
    }

    @PutMapping("/hospital-services/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<HospitalServiceDto> updateService(@PathVariable Long id, @Valid @RequestBody HospitalServiceRequest request) {
        return ResponseEntity.ok(setupService.updateService(id, request));
    }

    // --- Hospital Settings ---
    @GetMapping("/hospital-settings")
    public ResponseEntity<HospitalSettings> getSettings() {
        return ResponseEntity.ok(setupService.getSettings());
    }

    @PutMapping("/hospital-settings")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<HospitalSettings> updateSettings(@Valid @RequestBody HospitalSettingsRequest request) {
        return ResponseEntity.ok(setupService.updateSettings(request));
    }

    // --- Staff ---
    @GetMapping("/staff")
    @PreAuthorize("hasAnyRole('ADMIN', 'RECEPTIONIST', 'NURSE')")
    public ResponseEntity<List<StaffDto>> listStaff() {
        return ResponseEntity.ok(setupService.listStaff());
    }

    @PostMapping("/staff")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<StaffDto> createStaff(@Valid @RequestBody StaffRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(setupService.createStaff(request));
    }

    @PutMapping("/staff/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<StaffDto> updateStaff(@PathVariable Long id, @Valid @RequestBody StaffRequest request) {
        return ResponseEntity.ok(setupService.updateStaff(id, request));
    }
}

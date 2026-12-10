package com.medicare.controller;

import com.medicare.dto.OperationsDtos.*;
import com.medicare.entity.LabTest;
import com.medicare.entity.LabTestCatalog;
import com.medicare.security.UserPrincipal;
import com.medicare.service.HospitalSetupService;
import com.medicare.service.LabService;
import com.medicare.service.PatientService;
import com.medicare.service.PdfService;
import jakarta.validation.Valid;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/lab")
public class LabController {
    private final LabService labService;
    private final PdfService pdfService;
    private final HospitalSetupService setupService;

    public LabController(LabService labService, PdfService pdfService, HospitalSetupService setupService) {
        this.labService = labService;
        this.pdfService = pdfService;
        this.setupService = setupService;
    }

    @GetMapping("/catalog")
    public ResponseEntity<List<LabTestCatalog>> listCatalog(@RequestParam(defaultValue = "true") boolean activeOnly) {
        return ResponseEntity.ok(labService.listCatalog(activeOnly));
    }

    @PostMapping("/catalog")
    @PreAuthorize("hasAnyRole('ADMIN', 'LAB_TECH')")
    public ResponseEntity<LabTestCatalog> createCatalog(@Valid @RequestBody LabTestCatalogRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(labService.createCatalogItem(request));
    }

    @GetMapping("/requests")
    @PreAuthorize("hasAnyRole('ADMIN', 'DOCTOR', 'NURSE', 'LAB_TECH', 'RECEPTIONIST', 'PATIENT')")
    public ResponseEntity<List<LabTestDto>> listRequests(
            @RequestParam(required = false) Long patientId,
            @RequestParam(required = false) String status,
            @AuthenticationPrincipal UserPrincipal principal) {
        return ResponseEntity.ok(labService.listLabRequests(patientId, status, principal));
    }

    @GetMapping("/requests/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'DOCTOR', 'NURSE', 'LAB_TECH', 'PATIENT')")
    public ResponseEntity<LabTestDto> getRequest(
            @PathVariable Long id,
            @AuthenticationPrincipal UserPrincipal principal) {
        return ResponseEntity.ok(labService.getLabTest(id, principal));
    }

    @PostMapping("/requests")
    @PreAuthorize("hasAnyRole('ADMIN', 'DOCTOR', 'RECEPTIONIST', 'LAB_TECH')")
    public ResponseEntity<LabTestDto> createRequest(
            @Valid @RequestBody LabTestRequest request,
            @AuthenticationPrincipal UserPrincipal principal) {
        return ResponseEntity.status(HttpStatus.CREATED).body(labService.createLabRequest(request, principal));
    }

    @PatchMapping("/requests/{id}/status")
    @PreAuthorize("hasAnyRole('ADMIN', 'LAB_TECH')")
    public ResponseEntity<LabTestDto> updateStatus(
            @PathVariable Long id,
            @RequestBody Map<String, Object> body) {
        if (body == null || !(body.get("status") instanceof String status) || status.isBlank()) {
            throw new com.medicare.exception.BadRequestException("Lab status is required");
        }
        Long techId = null;
        Object rawTechId = body.get("assignedTechUserId");
        if (rawTechId != null) {
            try {
                techId = Long.valueOf(rawTechId.toString());
                if (techId <= 0) {
                    throw new NumberFormatException("ID must be positive");
                }
            } catch (NumberFormatException ex) {
                throw new com.medicare.exception.BadRequestException("assignedTechUserId must be a positive integer");
            }
        }
        String sampleId = body.get("sampleId") != null ? body.get("sampleId").toString() : null;
        return ResponseEntity.ok(labService.updateStatus(id, status, techId, sampleId));
    }

    @PostMapping("/requests/{id}/results")
    @PreAuthorize("hasAnyRole('ADMIN', 'LAB_TECH')")
    public ResponseEntity<LabTestDto> enterResult(
            @PathVariable Long id,
            @Valid @RequestBody LabResultRequest request,
            @AuthenticationPrincipal UserPrincipal principal) {
        return ResponseEntity.ok(labService.enterResult(id, request, principal));
    }

    @PostMapping(value = "/requests/{id}/report-file", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @PreAuthorize("hasAnyRole('ADMIN', 'LAB_TECH')")
    public ResponseEntity<LabTestDto> uploadReportFile(
            @PathVariable Long id,
            @RequestParam("file") MultipartFile file,
            @AuthenticationPrincipal UserPrincipal principal) {
        return ResponseEntity.ok(labService.uploadReportFile(id, file, principal));
    }

    @GetMapping("/requests/{id}/report-file")
    @PreAuthorize("hasAnyRole('ADMIN', 'DOCTOR', 'NURSE', 'LAB_TECH', 'PATIENT')")
    public ResponseEntity<Resource> downloadReportFile(
            @PathVariable Long id,
            @AuthenticationPrincipal UserPrincipal principal) {
        PatientService.DocumentResource doc = labService.loadReportFile(id, principal);
        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_PDF)
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + doc.fileName() + "\"")
                .body(doc.resource());
    }

    @GetMapping("/requests/{id}/pdf")
    @PreAuthorize("hasAnyRole('ADMIN', 'DOCTOR', 'NURSE', 'LAB_TECH', 'PATIENT')")
    public ResponseEntity<byte[]> downloadLabReportPdf(
            @PathVariable Long id,
            @AuthenticationPrincipal UserPrincipal principal) {
        LabTest lt = labService.findAndCheckAccess(id, principal);
        byte[] pdf = pdfService.generateLabReportPdf(lt, setupService.getSettings());
        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_PDF)
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + lt.getRequestCode() + ".pdf\"")
                .body(pdf);
    }
}

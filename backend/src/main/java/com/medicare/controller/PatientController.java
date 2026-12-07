package com.medicare.controller;

import com.medicare.dto.ClinicalDtos.PatientDto;
import com.medicare.dto.ClinicalDtos.PatientRequest;
import com.medicare.dto.OperationsDtos.PatientDocumentDto;
import com.medicare.security.UserPrincipal;
import com.medicare.service.*;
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

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/patients")
public class PatientController {
    private final PatientService patientService;
    private final AppointmentService appointmentService;
    private final ClinicalService clinicalService;
    private final BillingService billingService;
    private final LabService labService;

    public PatientController(
            PatientService patientService,
            AppointmentService appointmentService,
            ClinicalService clinicalService,
            BillingService billingService,
            LabService labService) {
        this.patientService = patientService;
        this.appointmentService = appointmentService;
        this.clinicalService = clinicalService;
        this.billingService = billingService;
        this.labService = labService;
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'RECEPTIONIST', 'DOCTOR', 'NURSE', 'PHARMACIST', 'LAB_TECH')")
    public ResponseEntity<List<PatientDto>> listPatients(
            @RequestParam(required = false) String search,
            @RequestParam(required = false) String bloodGroup,
            @RequestParam(required = false) String gender) {
        return ResponseEntity.ok(patientService.searchPatients(search, bloodGroup, gender));
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'RECEPTIONIST', 'DOCTOR', 'NURSE', 'PHARMACIST', 'LAB_TECH', 'PATIENT')")
    public ResponseEntity<PatientDto> getPatient(
            @PathVariable Long id,
            @AuthenticationPrincipal UserPrincipal principal) {
        return ResponseEntity.ok(patientService.getPatient(id, principal));
    }

    @GetMapping("/{id}/history")
    @PreAuthorize("hasAnyRole('ADMIN', 'RECEPTIONIST', 'DOCTOR', 'NURSE', 'PATIENT')")
    public ResponseEntity<Map<String, Object>> getPatientHistory(
            @PathVariable Long id,
            @AuthenticationPrincipal UserPrincipal principal) {
        PatientDto patient = patientService.getPatient(id, principal);
        Map<String, Object> history = new LinkedHashMap<>();
        history.put("patient", patient);
        history.put("appointments", appointmentService.listAppointments(null, null, id, null, null, principal));
        history.put("medicalRecords", clinicalService.getPatientMedicalRecords(id, principal));
        history.put("vitalSigns", clinicalService.getPatientVitals(id, principal));
        history.put("prescriptions", clinicalService.listPrescriptions(id, principal));
        history.put("labTests", labService.listLabRequests(id, null, principal));
        history.put("invoices", billingService.listInvoices(id, null, principal));
        history.put("documents", patientService.listDocuments(id, principal));
        return ResponseEntity.ok(history);
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'RECEPTIONIST')")
    public ResponseEntity<PatientDto> createPatient(@Valid @RequestBody PatientRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(patientService.createPatient(request));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'RECEPTIONIST', 'PATIENT')")
    public ResponseEntity<PatientDto> updatePatient(
            @PathVariable Long id,
            @Valid @RequestBody PatientRequest request,
            @AuthenticationPrincipal UserPrincipal principal) {
        return ResponseEntity.ok(patientService.updatePatient(id, request, principal));
    }

    @GetMapping("/{id}/documents")
    @PreAuthorize("hasAnyRole('ADMIN', 'RECEPTIONIST', 'DOCTOR', 'NURSE', 'PATIENT')")
    public ResponseEntity<List<PatientDocumentDto>> listDocuments(
            @PathVariable Long id,
            @AuthenticationPrincipal UserPrincipal principal) {
        return ResponseEntity.ok(patientService.listDocuments(id, principal));
    }

    @PostMapping(value = "/{id}/documents", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @PreAuthorize("hasAnyRole('ADMIN', 'RECEPTIONIST', 'DOCTOR', 'NURSE', 'PATIENT')")
    public ResponseEntity<PatientDocumentDto> uploadDocument(
            @PathVariable Long id,
            @RequestParam("file") MultipartFile file,
            @RequestParam(required = false) String title,
            @RequestParam(required = false) String documentType,
            @RequestParam(required = false) String notes,
            @AuthenticationPrincipal UserPrincipal principal) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(patientService.uploadDocument(id, file, title, documentType, notes, principal));
    }

    @GetMapping("/documents/{documentId}/download")
    @PreAuthorize("hasAnyRole('ADMIN', 'RECEPTIONIST', 'DOCTOR', 'NURSE', 'PATIENT')")
    public ResponseEntity<Resource> downloadDocument(
            @PathVariable Long documentId,
            @AuthenticationPrincipal UserPrincipal principal) {
        PatientService.DocumentResource doc = patientService.loadDocument(documentId, principal);
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(doc.contentType()))
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + doc.fileName() + "\"")
                .body(doc.resource());
    }
}

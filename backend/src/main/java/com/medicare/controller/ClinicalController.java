package com.medicare.controller;

import com.medicare.dto.ClinicalDtos.*;
import com.medicare.entity.Prescription;
import com.medicare.repository.PrescriptionRepository;
import com.medicare.security.UserPrincipal;
import com.medicare.service.ClinicalService;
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
@RequestMapping("/api")
public class ClinicalController {
    private final ClinicalService clinicalService;
    private final PrescriptionRepository prescriptionRepository;
    private final PdfService pdfService;
    private final HospitalSetupService setupService;

    public ClinicalController(
            ClinicalService clinicalService,
            PrescriptionRepository prescriptionRepository,
            PdfService pdfService,
            HospitalSetupService setupService) {
        this.clinicalService = clinicalService;
        this.prescriptionRepository = prescriptionRepository;
        this.pdfService = pdfService;
        this.setupService = setupService;
    }

    @GetMapping("/clinical/medical-records")
    @PreAuthorize("hasAnyRole('ADMIN', 'DOCTOR', 'NURSE', 'PATIENT')")
    public ResponseEntity<List<MedicalRecordDto>> listMedicalRecords(
            @RequestParam(required = false) Long patientId,
            @AuthenticationPrincipal UserPrincipal principal) {
        if (patientId != null) {
            return ResponseEntity.ok(clinicalService.getPatientMedicalRecords(patientId, principal));
        }
        return ResponseEntity.ok(clinicalService.listAllMedicalRecords(principal));
    }

    @PostMapping("/clinical/medical-records")
    @PreAuthorize("hasAnyRole('ADMIN', 'DOCTOR')")
    public ResponseEntity<MedicalRecordDto> createMedicalRecord(
            @Valid @RequestBody MedicalRecordRequest request,
            @AuthenticationPrincipal UserPrincipal principal) {
        return ResponseEntity.status(HttpStatus.CREATED).body(clinicalService.createMedicalRecord(request, principal));
    }

    @GetMapping("/clinical/vitals/patient/{patientId}")
    @PreAuthorize("hasAnyRole('ADMIN', 'DOCTOR', 'NURSE', 'PATIENT')")
    public ResponseEntity<List<VitalSignsDto>> getPatientVitals(
            @PathVariable Long patientId,
            @AuthenticationPrincipal UserPrincipal principal) {
        return ResponseEntity.ok(clinicalService.getPatientVitals(patientId, principal));
    }

    @PostMapping("/clinical/vitals")
    @PreAuthorize("hasAnyRole('ADMIN', 'DOCTOR', 'NURSE')")
    public ResponseEntity<VitalSignsDto> recordVitals(
            @Valid @RequestBody VitalSignsRequest request,
            @AuthenticationPrincipal UserPrincipal principal) {
        return ResponseEntity.status(HttpStatus.CREATED).body(clinicalService.recordVitals(request, principal));
    }

    @GetMapping("/prescriptions")
    @PreAuthorize("hasAnyRole('ADMIN', 'DOCTOR', 'NURSE', 'PHARMACIST', 'PATIENT')")
    public ResponseEntity<List<PrescriptionDto>> listPrescriptions(
            @RequestParam(required = false) Long patientId,
            @AuthenticationPrincipal UserPrincipal principal) {
        return ResponseEntity.ok(clinicalService.listPrescriptions(patientId, principal));
    }

    @GetMapping("/prescriptions/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'DOCTOR', 'NURSE', 'PHARMACIST', 'PATIENT')")
    public ResponseEntity<PrescriptionDto> getPrescription(
            @PathVariable Long id,
            @AuthenticationPrincipal UserPrincipal principal) {
        return ResponseEntity.ok(clinicalService.getPrescription(id, principal));
    }

    @PostMapping("/prescriptions")
    @PreAuthorize("hasAnyRole('ADMIN', 'DOCTOR')")
    public ResponseEntity<PrescriptionDto> createPrescription(
            @Valid @RequestBody PrescriptionRequest request,
            @AuthenticationPrincipal UserPrincipal principal) {
        return ResponseEntity.status(HttpStatus.CREATED).body(clinicalService.createPrescription(request, principal));
    }

    @GetMapping("/prescriptions/{id}/pdf")
    @PreAuthorize("hasAnyRole('ADMIN', 'DOCTOR', 'NURSE', 'PHARMACIST', 'PATIENT')")
    public ResponseEntity<byte[]> downloadPrescriptionPdf(
            @PathVariable Long id,
            @AuthenticationPrincipal UserPrincipal principal) {
        PrescriptionDto dto = clinicalService.getPrescription(id, principal);
        Prescription rx = prescriptionRepository.findById(dto.id()).orElseThrow();
        byte[] pdf = pdfService.generatePrescriptionPdf(rx, setupService.getSettings());
        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_PDF)
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + rx.getPrescriptionCode() + ".pdf\"")
                .body(pdf);
    }

    @GetMapping("/admissions")
    @PreAuthorize("hasAnyRole('ADMIN', 'DOCTOR', 'NURSE', 'RECEPTIONIST')")
    public ResponseEntity<List<AdmissionDto>> listAdmissions(@RequestParam(required = false) String status) {
        return ResponseEntity.ok(clinicalService.listAdmissions(status));
    }

    @PostMapping("/admissions")
    @PreAuthorize("hasAnyRole('ADMIN', 'DOCTOR', 'NURSE', 'RECEPTIONIST')")
    public ResponseEntity<AdmissionDto> createAdmission(@Valid @RequestBody AdmissionRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(clinicalService.createAdmission(request));
    }

    @PatchMapping("/admissions/{id}/care-notes")
    @PreAuthorize("hasAnyRole('ADMIN', 'DOCTOR', 'NURSE')")
    public ResponseEntity<AdmissionDto> updateCareNotes(
            @PathVariable Long id,
            @RequestBody Map<String, String> body) {
        return ResponseEntity.ok(clinicalService.updateCareNotes(id, body.get("careNotes"), body.get("status")));
    }
}

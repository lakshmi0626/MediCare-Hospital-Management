package com.medicare.service;

import com.medicare.dto.ClinicalDtos.PatientDto;
import com.medicare.dto.ClinicalDtos.PatientRequest;
import com.medicare.dto.OperationsDtos.PatientDocumentDto;
import com.medicare.entity.*;
import com.medicare.exception.BadRequestException;
import com.medicare.exception.ForbiddenException;
import com.medicare.exception.ResourceNotFoundException;
import com.medicare.repository.PatientDocumentRepository;
import com.medicare.repository.PatientRepository;
import com.medicare.repository.UserRepository;
import com.medicare.security.UserPrincipal;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.time.LocalDate;
import java.util.List;

@Service
public class PatientService {
    private final PatientRepository patientRepository;
    private final PatientDocumentRepository documentRepository;
    private final UserRepository userRepository;
    private final FileStorageService fileStorageService;
    private final AuditService auditService;

    public PatientService(
            PatientRepository patientRepository,
            PatientDocumentRepository documentRepository,
            UserRepository userRepository,
            FileStorageService fileStorageService,
            AuditService auditService) {
        this.patientRepository = patientRepository;
        this.documentRepository = documentRepository;
        this.userRepository = userRepository;
        this.fileStorageService = fileStorageService;
        this.auditService = auditService;
    }

    public List<PatientDto> searchPatients(String search, String bloodGroup, String gender) {
        String normalizedSearch = search != null ? search.trim() : null;
        String normalizedBlood = bloodGroup != null && !bloodGroup.isBlank() ? bloodGroup.trim().toUpperCase() : null;
        String normalizedGender = gender != null && !gender.isBlank() ? gender.trim() : null;
        return patientRepository.searchPatients(normalizedSearch, normalizedBlood, normalizedGender)
                .stream()
                .map(this::toDto)
                .toList();
    }

    public PatientDto getPatient(Long id, UserPrincipal principal) {
        Patient patient = findAndCheckAccess(id, principal);
        auditService.log("VIEW_PATIENT", "PATIENT", patient.getPatientCode(), "Accessed patient profile");
        return toDto(patient);
    }

    @Transactional
    public PatientDto createPatient(PatientRequest req) {
        Patient p = new Patient();
        p.setPatientCode(generatePatientCode());
        applyRequest(p, req);
        p.setRegistrationDate(LocalDate.now());
        p.setActive(true);
        p = patientRepository.save(p);
        auditService.log("CREATE_PATIENT", "PATIENT", p.getPatientCode(), "Registered patient " + p.getFullName());
        return toDto(p);
    }

    @Transactional
    public PatientDto updatePatient(Long id, PatientRequest req, UserPrincipal principal) {
        Patient p = findAndCheckAccess(id, principal);
        applyRequest(p, req);
        p = patientRepository.save(p);
        auditService.log("UPDATE_PATIENT", "PATIENT", p.getPatientCode(), "Updated patient profile");
        return toDto(p);
    }

    @Transactional
    public PatientDocumentDto uploadDocument(Long patientId, MultipartFile file, String title, String documentType, String notes, UserPrincipal principal) {
        Patient patient = findAndCheckAccess(patientId, principal);
        requireDocumentTextLength(title, 200, "Document title");
        requireDocumentTextLength(documentType, 60, "Document type");
        FileStorageService.StoredFile stored = fileStorageService.store(file, "patient_" + patientId);

        User uploader = userRepository.findById(principal.getId()).orElse(null);
        PatientDocument doc = new PatientDocument();
        doc.setPatient(patient);
        doc.setUploadedBy(uploader);
        doc.setTitle(title != null && !title.isBlank() ? title.trim() : stored.originalName());
        doc.setDocumentType(documentType != null && !documentType.isBlank() ? documentType.trim() : "MEDICAL_RECORD");
        doc.setFileName(stored.originalName());
        doc.setStoredPath(stored.relativePath());
        doc.setContentType(stored.contentType());
        doc.setFileSizeBytes(stored.sizeBytes());
        doc.setNotes(notes);
        doc = documentRepository.save(doc);

        auditService.log("UPLOAD_PATIENT_DOCUMENT", "PATIENT_DOCUMENT", doc.getId().toString(),
                "Uploaded document " + doc.getFileName() + " for " + patient.getPatientCode());
        return toDocumentDto(doc);
    }

    public List<PatientDocumentDto> listDocuments(Long patientId, UserPrincipal principal) {
        findAndCheckAccess(patientId, principal);
        return documentRepository.findByPatientIdOrderByUploadedAtDesc(patientId)
                .stream()
                .map(this::toDocumentDto)
                .toList();
    }

    public DocumentResource loadDocument(Long documentId, UserPrincipal principal) {
        PatientDocument doc = documentRepository.findById(documentId)
                .orElseThrow(() -> new ResourceNotFoundException("Document not found"));
        findAndCheckAccess(doc.getPatient().getId(), principal);
        Resource resource = fileStorageService.loadAsResource(doc.getStoredPath());
        auditService.log("DOWNLOAD_PATIENT_DOCUMENT", "PATIENT_DOCUMENT", documentId.toString(),
                "Downloaded " + doc.getFileName());
        return new DocumentResource(doc.getFileName(), doc.getContentType(), resource);
    }

    public Patient findAndCheckAccess(Long patientId, UserPrincipal principal) {
        if (patientId == null || patientId <= 0) {
            throw new BadRequestException("Patient ID must be a positive integer");
        }
        Patient patient = patientRepository.findById(patientId)
                .orElseThrow(() -> new ResourceNotFoundException("Patient not found"));
        if (principal != null && principal.getRoleName() == RoleName.PATIENT) {
            if (patient.getUser() == null || !patient.getUser().getId().equals(principal.getId())) {
                throw new ForbiddenException("Patients may only access their own records");
            }
        }
        return patient;
    }

    private void applyRequest(Patient p, PatientRequest req) {
        if (req == null) {
            throw new BadRequestException("Patient profile payload is required");
        }
        if (req.dateOfBirth() != null && req.dateOfBirth().isAfter(LocalDate.now())) {
            throw new BadRequestException("Date of birth cannot be in the future");
        }
        if (req.fullName() == null || req.fullName().isBlank()) {
            throw new BadRequestException("Patient name is required");
        }
        requireMaxLength(req.fullName(), 150, "Patient name");
        requireMaxLength(req.gender(), 20, "Patient gender");
        requireMaxLength(req.phone(), 30, "Patient phone");
        requireMaxLength(req.email(), 150, "Patient email");
        requireMaxLength(req.emergencyContactName(), 150, "Emergency contact name");
        requireMaxLength(req.emergencyContactPhone(), 30, "Emergency contact phone");
        requireMaxLength(req.bloodGroup(), 10, "Blood group");
        requireMaxLength(req.address(), 500, "Patient address");
        requireMaxLength(req.allergies(), 2000, "Patient allergies");
        requireMaxLength(req.chronicConditions(), 2000, "Chronic conditions");
        if (req.gender() == null || req.gender().isBlank()) {
            throw new BadRequestException("Patient gender is required");
        }
        if (req.phone() == null || req.phone().isBlank()) {
            throw new BadRequestException("Patient phone is required");
        }
        if (req.email() != null && !req.email().isBlank()
                && !req.email().trim().matches("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$")) {
            throw new BadRequestException("Patient email address is invalid");
        }
        p.setFullName(req.fullName().trim());
        p.setDateOfBirth(req.dateOfBirth());
        p.setGender(req.gender().trim());
        p.setPhone(req.phone().trim());
        p.setEmail(req.email() != null && !req.email().isBlank() ? req.email().trim().toLowerCase() : null);
        p.setAddress(trimToNull(req.address()));
        p.setEmergencyContactName(trimToNull(req.emergencyContactName()));
        p.setEmergencyContactPhone(trimToNull(req.emergencyContactPhone()));
        p.setBloodGroup(req.bloodGroup() != null && !req.bloodGroup().isBlank() ? req.bloodGroup().trim().toUpperCase() : null);
        p.setAllergies(trimToNull(req.allergies()));
        p.setChronicConditions(trimToNull(req.chronicConditions()));
    }

    private void requireDocumentTextLength(String value, int maxLength, String fieldName) {
        if (value != null && value.length() > maxLength) {
            throw new BadRequestException(fieldName + " must not exceed " + maxLength + " characters");
        }
    }

    private void requireMaxLength(String value, int maxLength, String fieldName) {
        if (value != null && value.length() > maxLength) {
            throw new BadRequestException(fieldName + " must not exceed " + maxLength + " characters");
        }
    }

    private String trimToNull(String value) {
        if (value == null) return null;
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }

    private String generatePatientCode() {
        int year = LocalDate.now().getYear();
        long count = patientRepository.count() + 1;
        String code;
        do {
            code = String.format("PAT-%d-%04d", year, count++);
        } while (patientRepository.existsByPatientCode(code));
        return code;
    }

    public PatientDto toDto(Patient p) {
        return new PatientDto(
                p.getId(), p.getPatientCode(),
                p.getUser() != null ? p.getUser().getId() : null,
                p.getFullName(), p.getDateOfBirth(), p.getGender(), p.getPhone(),
                p.getEmail(), p.getAddress(), p.getEmergencyContactName(),
                p.getEmergencyContactPhone(), p.getBloodGroup(), p.getAllergies(),
                p.getChronicConditions(), p.getRegistrationDate(), p.isActive()
        );
    }

    private PatientDocumentDto toDocumentDto(PatientDocument d) {
        return new PatientDocumentDto(
                d.getId(), d.getPatient().getId(), d.getTitle(), d.getDocumentType(),
                d.getFileName(), d.getContentType(), d.getFileSizeBytes(), d.getNotes(),
                d.getUploadedBy() != null ? d.getUploadedBy().getFullName() : "System",
                d.getUploadedAt()
        );
    }

    public record DocumentResource(String fileName, String contentType, Resource resource) {}
}

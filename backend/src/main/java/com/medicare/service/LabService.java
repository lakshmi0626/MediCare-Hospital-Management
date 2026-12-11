package com.medicare.service;

import com.medicare.dto.OperationsDtos.*;
import com.medicare.entity.*;
import com.medicare.exception.BadRequestException;
import com.medicare.exception.ForbiddenException;
import com.medicare.exception.ResourceNotFoundException;
import com.medicare.repository.*;
import com.medicare.security.UserPrincipal;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

@Service
public class LabService {
    private final LabTestCatalogRepository catalogRepository;
    private final LabTestRepository labTestRepository;
    private final LabResultRepository labResultRepository;
    private final PatientRepository patientRepository;
    private final DoctorRepository doctorRepository;
    private final AppointmentRepository appointmentRepository;
    private final UserRepository userRepository;
    private final FileStorageService fileStorageService;
    private final NotificationService notificationService;
    private final AuditService auditService;

    public LabService(
            LabTestCatalogRepository catalogRepository,
            LabTestRepository labTestRepository,
            LabResultRepository labResultRepository,
            PatientRepository patientRepository,
            DoctorRepository doctorRepository,
            AppointmentRepository appointmentRepository,
            UserRepository userRepository,
            FileStorageService fileStorageService,
            NotificationService notificationService,
            AuditService auditService) {
        this.catalogRepository = catalogRepository;
        this.labTestRepository = labTestRepository;
        this.labResultRepository = labResultRepository;
        this.patientRepository = patientRepository;
        this.doctorRepository = doctorRepository;
        this.appointmentRepository = appointmentRepository;
        this.userRepository = userRepository;
        this.fileStorageService = fileStorageService;
        this.notificationService = notificationService;
        this.auditService = auditService;
    }

    public List<LabTestCatalog> listCatalog(boolean activeOnly) {
        return activeOnly ? catalogRepository.findByActiveTrueOrderByNameAsc() : catalogRepository.findAll();
    }

    @Transactional
    public LabTestCatalog createCatalogItem(LabTestCatalogRequest req) {
        if (req == null) throw new BadRequestException("Lab catalog request is required");
        requireCatalogText(req.testCode(), 40, "Test code");
        requireCatalogText(req.name(), 150, "Test name");
        requireCatalogText(req.category(), 80, "Test category");
        requireCatalogText(req.sampleType(), 80, "Sample type");
        requireOptionalCatalogText(req.normalRange(), 120, "Normal range");
        requireOptionalCatalogText(req.unit(), 30, "Unit");
        if (req.fee() == null || req.fee().signum() < 0) throw new BadRequestException("Lab test fee must be zero or greater");
        if (req.turnaroundHours() < 1) throw new BadRequestException("Turnaround hours must be positive");
        LabTestCatalog c = new LabTestCatalog();
        c.setTestCode(req.testCode().trim().toUpperCase());
        c.setName(req.name().trim());
        c.setCategory(req.category().trim());
        c.setSampleType(req.sampleType().trim());
        c.setNormalRange(req.normalRange());
        c.setUnit(req.unit());
        c.setFee(req.fee());
        c.setTurnaroundHours(req.turnaroundHours() > 0 ? req.turnaroundHours() : 24);
        c.setActive(req.active() == null || req.active());
        return catalogRepository.save(c);
    }

    public List<LabTestDto> listLabRequests(Long patientId, String statusStr, UserPrincipal principal) {
        if (principal != null && principal.getRoleName() == RoleName.PATIENT) {
            Patient p = patientRepository.findByUserId(principal.getId())
                    .orElseThrow(() -> new ResourceNotFoundException("Patient profile not found"));
            return labTestRepository.findByPatientIdOrderByRequestedAtDesc(p.getId())
                    .stream().map(this::toDto).toList();
        }
        if (patientId != null) {
            return labTestRepository.findByPatientIdOrderByRequestedAtDesc(patientId)
                    .stream().map(this::toDto).toList();
        }
        if (statusStr != null && !statusStr.isBlank()) {
            LabTestStatus st;
            try {
                st = LabTestStatus.valueOf(statusStr.trim().toUpperCase());
            } catch (IllegalArgumentException e) {
                throw new BadRequestException("Invalid lab status: " + statusStr);
            }
            return labTestRepository.findByStatusOrderByRequestedAtDesc(st).stream().map(this::toDto).toList();
        }
        return labTestRepository.findAllByOrderByRequestedAtDesc().stream().map(this::toDto).toList();
    }

    public LabTestDto getLabTest(Long id, UserPrincipal principal) {
        validateRequiredId(id, "Lab test ID");
        LabTest lt = labTestRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Lab test request not found"));
        enforceReadAccess(lt, principal);
        return toDto(lt);
    }

    @Transactional
    public LabTestDto createLabRequest(LabTestRequest req, UserPrincipal principal) {
        if (req == null || req.patientId() == null || req.patientId() <= 0) {
            throw new BadRequestException("Lab request and a valid patient ID are required");
        }
        validateOptionalId(req.doctorId(), "Doctor ID");
        validateOptionalId(req.appointmentId(), "Appointment ID");
        validateOptionalId(req.catalogTestId(), "Catalog test ID");
        validateOptionalId(req.assignedTechUserId(), "Technician user ID");
        Patient patient = patientRepository.findById(req.patientId())
                .orElseThrow(() -> new ResourceNotFoundException("Patient not found"));

        LabTest lt = new LabTest();
        lt.setRequestCode(generateRequestCode());
        lt.setPatient(patient);

        if (req.doctorId() != null) {
            lt.setDoctor(doctorRepository.findById(req.doctorId())
                    .orElseThrow(() -> new ResourceNotFoundException("Doctor not found")));
        } else if (principal != null && principal.getRoleName() == RoleName.DOCTOR) {
            doctorRepository.findByUserId(principal.getId()).ifPresent(lt::setDoctor);
        }
        if (req.appointmentId() != null) {
            lt.setAppointment(appointmentRepository.findById(req.appointmentId())
                    .orElseThrow(() -> new ResourceNotFoundException("Appointment not found")));
        }
        if (req.catalogTestId() != null) {
            LabTestCatalog cat = catalogRepository.findById(req.catalogTestId())
                    .orElseThrow(() -> new ResourceNotFoundException("Catalog test not found"));
            lt.setCatalogTest(cat);
            lt.setTestName(cat.getName());
            lt.setCategory(cat.getCategory());
        } else {
            if (req.testName() == null || req.testName().isBlank()) {
                throw new BadRequestException("Test name or catalog test ID is required");
            }
            lt.setTestName(req.testName().trim());
            lt.setCategory(req.category() != null && !req.category().isBlank() ? req.category().trim() : "General");
        }
        if (req.assignedTechUserId() != null) {
            lt.setAssignedTech(userRepository.findById(req.assignedTechUserId())
                    .orElseThrow(() -> new ResourceNotFoundException("Technician not found")));
        }
        lt.setPriority(req.priority() != null && !req.priority().isBlank() ? req.priority().trim().toUpperCase() : "ROUTINE");
        lt.setClinicalNotes(req.clinicalNotes());
        lt.setStatus(LabTestStatus.REQUESTED);
        lt = labTestRepository.save(lt);

        auditService.log("CREATE_LAB_REQUEST", "LAB_TEST", lt.getRequestCode(),
                "Requested " + lt.getTestName() + " for " + patient.getPatientCode());
        return toDto(lt);
    }

    @Transactional
    public LabTestDto updateStatus(Long id, String statusStr, Long assignedTechUserId, String sampleId) {
        validateRequiredId(id, "Lab test ID");
        validateOptionalId(assignedTechUserId, "Technician user ID");
        LabTest lt = labTestRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Lab test request not found"));
        if (statusStr == null || statusStr.isBlank()) {
            throw new BadRequestException("Lab status is required");
        }
        LabTestStatus next;
        try {
            next = LabTestStatus.valueOf(statusStr.trim().toUpperCase());
        } catch (IllegalArgumentException e) {
            throw new BadRequestException("Invalid lab status: " + statusStr);
        }
        LabTestStatus current = lt.getStatus();
        if (current == LabTestStatus.DELIVERED && next != LabTestStatus.DELIVERED) {
            throw new BadRequestException("Cannot modify a delivered lab test report");
        }
        if (current == LabTestStatus.COMPLETED
                && next != LabTestStatus.COMPLETED
                && next != LabTestStatus.DELIVERED) {
            throw new BadRequestException("Completed lab test can only transition to DELIVERED");
        }
        if (!isAllowedStatusTransition(current, next)) {
            throw new BadRequestException("Invalid lab status transition from " + current + " to " + next);
        }
        lt.setStatus(next);
        if (assignedTechUserId != null) {
            lt.setAssignedTech(userRepository.findById(assignedTechUserId)
                    .orElseThrow(() -> new ResourceNotFoundException("Technician not found")));
        }
        if (next == LabTestStatus.SAMPLE_COLLECTED && lt.getSampleCollectedAt() == null) {
            lt.setSampleCollectedAt(LocalDateTime.now());
            lt.setSampleId(sampleId != null && !sampleId.isBlank() ? sampleId.trim() : "SMP-" + lt.getId());
        }
        lt = labTestRepository.save(lt);
        auditService.log("UPDATE_LAB_STATUS", "LAB_TEST", lt.getRequestCode(), "Status -> " + next.name());
        return toDto(lt);
    }

    @Transactional
    public LabTestDto enterResult(Long labTestId, LabResultRequest req, UserPrincipal principal) {
        validateRequiredId(labTestId, "Lab test ID");
        if (req == null || req.resultValue() == null || req.resultValue().isBlank()) throw new BadRequestException("Lab result value is required");
        LabTest lt = labTestRepository.findById(labTestId)
                .orElseThrow(() -> new ResourceNotFoundException("Lab test request not found"));
        if (lt.getStatus() == LabTestStatus.DELIVERED) {
            throw new BadRequestException("Cannot modify results for an already delivered lab report");
        }

        LabResult res = labResultRepository.findByLabTestId(labTestId).orElseGet(LabResult::new);
        res.setLabTest(lt);
        res.setResultValue(req.resultValue().trim());
        res.setReferenceRange(req.referenceRange() != null ? req.referenceRange()
                : (lt.getCatalogTest() != null ? lt.getCatalogTest().getNormalRange() : null));
        res.setUnit(req.unit() != null ? req.unit()
                : (lt.getCatalogTest() != null ? lt.getCatalogTest().getUnit() : null));
        res.setInterpretation(req.interpretation());
        res.setRemarks(req.remarks());
        res.setCompletedAt(LocalDateTime.now());
        if (principal != null) {
            userRepository.findById(principal.getId()).ifPresent(res::setEnteredBy);
        }
        res = labResultRepository.save(res);

        lt.setLabResult(res);
        lt.setStatus(LabTestStatus.COMPLETED);
        lt = labTestRepository.save(lt);

        notificationService.notifyUser(lt.getPatient().getUser(),
                "Lab Report Ready",
                "Your lab report for " + lt.getTestName() + " (" + lt.getRequestCode() + ") is ready.",
                "LAB", "/laboratory");
        if (lt.getDoctor() != null) {
            notificationService.notifyUser(lt.getDoctor().getUser(),
                    "Lab Result Completed",
                    "Results entered for " + lt.getPatient().getFullName() + " - " + lt.getTestName(),
                    "LAB", "/laboratory");
        }
        auditService.log("ENTER_LAB_RESULT", "LAB_TEST", lt.getRequestCode(), "Entered lab result");
        return toDto(lt);
    }

    @Transactional
    public LabTestDto uploadReportFile(Long labTestId, MultipartFile file, UserPrincipal principal) {
        validateRequiredId(labTestId, "Lab test ID");
        LabTest lt = labTestRepository.findById(labTestId)
                .orElseThrow(() -> new ResourceNotFoundException("Lab test request not found"));
        LabResult res = labResultRepository.findByLabTestId(labTestId)
                .orElseThrow(() -> new BadRequestException("Please enter lab result values before attaching a report file"));
        FileStorageService.StoredFile stored = fileStorageService.store(file, "lab_" + labTestId);
        res.setReportFileName(stored.originalName());
        res.setReportStoredPath(stored.relativePath());
        labResultRepository.save(res);
        auditService.log("UPLOAD_LAB_REPORT_FILE", "LAB_TEST", lt.getRequestCode(), "Uploaded file " + stored.originalName());
        return toDto(lt);
    }

    public PatientService.DocumentResource loadReportFile(Long labTestId, UserPrincipal principal) {
        validateRequiredId(labTestId, "Lab test ID");
        LabTest lt = labTestRepository.findById(labTestId)
                .orElseThrow(() -> new ResourceNotFoundException("Lab test request not found"));
        enforceReadAccess(lt, principal);
        LabResult res = lt.getLabResult();
        if (res == null || res.getReportStoredPath() == null) {
            throw new ResourceNotFoundException("No uploaded file found for this lab report");
        }
        Resource resource = fileStorageService.loadAsResource(res.getReportStoredPath());
        return new PatientService.DocumentResource(res.getReportFileName(), "application/pdf", resource);
    }

    public LabTest findAndCheckAccess(Long labTestId, UserPrincipal principal) {
        validateRequiredId(labTestId, "Lab test ID");
        LabTest lt = labTestRepository.findById(labTestId)
                .orElseThrow(() -> new ResourceNotFoundException("Lab test request not found"));
        enforceReadAccess(lt, principal);
        return lt;
    }


    private void validateRequiredId(Long id, String fieldName) {
        if (id == null || id <= 0) throw new BadRequestException(fieldName + " must be a positive integer");
=======
    private void requireCatalogText(String value, int maxLength, String fieldName) {
        if (value == null || value.isBlank()) throw new BadRequestException(fieldName + " is required");
        if (value.trim().length() > maxLength) throw new BadRequestException(fieldName + " must not exceed " + maxLength + " characters");
    }

    private void requireOptionalCatalogText(String value, int maxLength, String fieldName) {
        if (value != null && value.length() > maxLength) throw new BadRequestException(fieldName + " must not exceed " + maxLength + " characters");

    }

    private void validateOptionalId(Long id, String fieldName) {
        if (id != null && id <= 0) {
            throw new BadRequestException(fieldName + " must be a positive integer");
        }
    }

    private boolean isAllowedStatusTransition(LabTestStatus current, LabTestStatus next) {
        if (current == next) {
            return true;
        }
        return switch (current) {
            case REQUESTED -> next == LabTestStatus.SAMPLE_COLLECTED;
            case SAMPLE_COLLECTED -> next == LabTestStatus.PROCESSING;
            case PROCESSING -> next == LabTestStatus.COMPLETED;
            case COMPLETED -> next == LabTestStatus.DELIVERED;
            case DELIVERED -> false;
        };
    }

    private String generateRequestCode() {
        int year = LocalDate.now().getYear();
        long seq = labTestRepository.count() + 1;
        String code;
        do {
            code = String.format("LAB-%d-%04d", year, seq++);
        } while (labTestRepository.existsByRequestCode(code));
        return code;
    }

    private void enforceReadAccess(LabTest lt, UserPrincipal principal) {
        if (principal != null && principal.getRoleName() == RoleName.PATIENT) {
            if (lt.getPatient().getUser() == null || !lt.getPatient().getUser().getId().equals(principal.getId())) {
                throw new ForbiddenException("Patients may only access their own lab reports");
            }
        }
    }

    public LabTestDto toDto(LabTest lt) {
        LabResult r = lt.getLabResult();
        LabResultDto rDto = r == null ? null : new LabResultDto(
                r.getId(), r.getResultValue(), r.getReferenceRange(), r.getUnit(),
                r.getInterpretation(), r.getRemarks(), r.getReportFileName(),
                r.getEnteredBy() != null ? r.getEnteredBy().getFullName() : "Lab Technician",
                r.getCompletedAt()
        );
        return new LabTestDto(
                lt.getId(), lt.getRequestCode(),
                lt.getPatient().getId(), lt.getPatient().getPatientCode(), lt.getPatient().getFullName(),
                lt.getDoctor() != null ? lt.getDoctor().getId() : null,
                lt.getDoctor() != null ? lt.getDoctor().getFullName() : null,
                lt.getAppointment() != null ? lt.getAppointment().getId() : null,
                lt.getCatalogTest() != null ? lt.getCatalogTest().getId() : null,
                lt.getTestName(), lt.getCategory(),
                lt.getAssignedTech() != null ? lt.getAssignedTech().getId() : null,
                lt.getAssignedTech() != null ? lt.getAssignedTech().getFullName() : null,
                lt.getStatus().name(), lt.getPriority(), lt.getSampleCollectedAt(), lt.getSampleId(),
                lt.getClinicalNotes(), lt.getRequestedAt(), rDto
        );
    }
}

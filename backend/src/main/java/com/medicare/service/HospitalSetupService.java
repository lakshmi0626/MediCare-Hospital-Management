package com.medicare.service;

import com.medicare.dto.OperationsDtos.*;
import com.medicare.entity.*;
import com.medicare.exception.BadRequestException;
import com.medicare.exception.ConflictException;
import com.medicare.exception.ResourceNotFoundException;
import com.medicare.repository.*;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

@Service
public class HospitalSetupService {
    private final DepartmentRepository departmentRepository;
    private final HospitalServiceRepository hospitalServiceRepository;
    private final HospitalSettingsRepository settingsRepository;
    private final StaffRepository staffRepository;
    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuditService auditService;

    public HospitalSetupService(
            DepartmentRepository departmentRepository,
            HospitalServiceRepository hospitalServiceRepository,
            HospitalSettingsRepository settingsRepository,
            StaffRepository staffRepository,
            UserRepository userRepository,
            RoleRepository roleRepository,
            PasswordEncoder passwordEncoder,
            AuditService auditService) {
        this.departmentRepository = departmentRepository;
        this.hospitalServiceRepository = hospitalServiceRepository;
        this.settingsRepository = settingsRepository;
        this.staffRepository = staffRepository;
        this.userRepository = userRepository;
        this.roleRepository = roleRepository;
        this.passwordEncoder = passwordEncoder;
        this.auditService = auditService;
    }

    private void validateHospitalServiceRequest(HospitalServiceRequest req) {
        if (req == null) throw new BadRequestException("Hospital service request is required");
        if (req.code() == null || req.code().isBlank()
                || req.name() == null || req.name().isBlank()
                || req.category() == null || req.category().isBlank()
                || req.unitPrice() == null || req.unitPrice().compareTo(BigDecimal.ZERO) < 0) {
            throw new BadRequestException("Service code, name, category, and a non-negative unit price are required");
        }
    }

    public List<DepartmentDto> listDepartments(boolean activeOnly) {
        List<Department> depts = activeOnly ? departmentRepository.findByActiveTrueOrderByNameAsc() : departmentRepository.findAll();
        return depts.stream().map(this::toDepartmentDto).toList();
    }

    @Transactional
    public DepartmentDto createDepartment(DepartmentRequest req) {
        if (req == null) throw new BadRequestException("Department request is required");
        if (req.code() == null || req.code().isBlank() || req.name() == null || req.name().isBlank()) {
            throw new BadRequestException("Department name and code are required");
        }
        if (departmentRepository.existsByCode(req.code().trim().toUpperCase())) {
            throw new ConflictException("Department code already exists");
        }
        Department d = new Department();
        d.setName(req.name().trim());
        d.setCode(req.code().trim().toUpperCase());
        d.setDescription(req.description());
        d.setHeadDoctorName(req.headDoctorName());
        d.setLocation(req.location());
        d.setPhone(req.phone());
        d.setActive(req.active() == null || req.active());
        d = departmentRepository.save(d);
        auditService.log("CREATE_DEPARTMENT", "DEPARTMENT", d.getCode(), "Created department " + d.getName());
        return toDepartmentDto(d);
    }

    @Transactional
    public DepartmentDto updateDepartment(Long id, DepartmentRequest req) {
        if (req == null) throw new BadRequestException("Department request is required");
        if (req.code() == null || req.code().isBlank() || req.name() == null || req.name().isBlank()) {
            throw new BadRequestException("Department name and code are required");
        }
        Department d = departmentRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Department not found"));
        String normalizedCode = req.code().trim().toUpperCase();
        departmentRepository.findByCode(normalizedCode).ifPresent(existing -> {
            if (!existing.getId().equals(id)) {
                throw new ConflictException("Department code already exists");
            }
        });
        d.setName(req.name().trim());
        d.setCode(normalizedCode);
        d.setDescription(req.description());
        d.setHeadDoctorName(req.headDoctorName());
        d.setLocation(req.location());
        d.setPhone(req.phone());
        if (req.active() != null) d.setActive(req.active());
        d = departmentRepository.save(d);
        auditService.log("UPDATE_DEPARTMENT", "DEPARTMENT", d.getCode(), "Updated department " + d.getName());
        return toDepartmentDto(d);
    }

    public List<HospitalServiceDto> listServices() {
        return hospitalServiceRepository.findAll().stream().map(this::toServiceDto).toList();
    }

    @Transactional
    public HospitalServiceDto createService(HospitalServiceRequest req) {
        validateHospitalServiceRequest(req);
        if (hospitalServiceRepository.existsByCode(req.code().trim().toUpperCase())) {
            throw new ConflictException("Service code already exists");
        }
        HospitalService s = new HospitalService();
        s.setCode(req.code().trim().toUpperCase());
        s.setName(req.name().trim());
        s.setCategory(req.category().trim());
        if (req.departmentId() != null) {
            s.setDepartment(departmentRepository.findById(req.departmentId())
                    .orElseThrow(() -> new ResourceNotFoundException("Department not found")));
        }
        s.setUnitPrice(req.unitPrice());
        s.setDescription(req.description());
        s.setActive(req.active() == null || req.active());
        s = hospitalServiceRepository.save(s);
        auditService.log("CREATE_HOSPITAL_SERVICE", "SERVICE", s.getCode(), "Created hospital service " + s.getName());
        return toServiceDto(s);
    }

    @Transactional
    public HospitalServiceDto updateService(Long id, HospitalServiceRequest req) {
        validateHospitalServiceRequest(req);
        HospitalService s = hospitalServiceRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Hospital service not found"));
        String normalizedCode = req.code().trim().toUpperCase();
        hospitalServiceRepository.findByCode(normalizedCode).ifPresent(existing -> {
            if (!existing.getId().equals(id)) {
                throw new ConflictException("Service code already exists");
            }
        });
        s.setCode(normalizedCode);
        s.setName(req.name().trim());
        s.setCategory(req.category().trim());
        if (req.departmentId() != null) {
            s.setDepartment(departmentRepository.findById(req.departmentId())
                    .orElseThrow(() -> new ResourceNotFoundException("Department not found")));
        } else {
            s.setDepartment(null);
        }
        s.setUnitPrice(req.unitPrice());
        s.setDescription(req.description());
        if (req.active() != null) s.setActive(req.active());
        s = hospitalServiceRepository.save(s);
        auditService.log("UPDATE_HOSPITAL_SERVICE", "SERVICE", s.getCode(), "Updated hospital service " + s.getName());
        return toServiceDto(s);
    }

    public HospitalSettings getSettings() {
        return settingsRepository.findAll().stream().findFirst().orElseGet(() -> {
            HospitalSettings s = new HospitalSettings();
            s.setHospitalName("MediCare Multi-Specialty Hospital");
            s.setTagline("Compassionate Care, Clinical Excellence");
            s.setAddress("42 Health Avenue, Bengaluru, Karnataka 560001");
            s.setPhone("+91 80 4100 8000");
            s.setEmail("care@medicare-hms.example");
            return settingsRepository.save(s);
        });
    }

    @Transactional
    public HospitalSettings updateSettings(HospitalSettingsRequest req) {
        if (req == null) throw new BadRequestException("Hospital settings request is required");
        if (req.defaultTaxRate() == null || req.currencySymbol() == null || req.currencySymbol().isBlank()
                || req.hospitalName() == null || req.hospitalName().isBlank()) {
            throw new BadRequestException("Hospital name, currency symbol, and tax rate are required");
        }
        if (req.defaultTaxRate().compareTo(BigDecimal.ZERO) < 0 || req.defaultTaxRate().compareTo(BigDecimal.valueOf(100)) > 0) {
            throw new BadRequestException("Default tax rate must be between 0 and 100");
        }
        HospitalSettings s = getSettings();
        s.setHospitalName(req.hospitalName().trim());
        s.setTagline(req.tagline());
        s.setAddress(req.address());
        s.setPhone(req.phone());
        s.setEmail(req.email());
        s.setWebsite(req.website());
        s.setRegistrationNumber(req.registrationNumber());
        s.setGstNumber(req.gstNumber());
        s.setDefaultTaxRate(req.defaultTaxRate());
        s.setCurrencySymbol(req.currencySymbol().trim());
        s = settingsRepository.save(s);
        auditService.log("UPDATE_HOSPITAL_SETTINGS", "SETTINGS", s.getId().toString(), "Updated hospital configuration");
        return s;
    }

    public List<StaffDto> listStaff() {
        return staffRepository.findAll().stream().map(this::toStaffDto).toList();
    }

    @Transactional
    public StaffDto createStaff(StaffRequest req) {
        if (req == null || req.fullName() == null || req.fullName().isBlank()
                || req.designation() == null || req.designation().isBlank()
                || req.staffRole() == null || req.staffRole().isBlank()
                || req.phone() == null || req.phone().isBlank()) {
            throw new BadRequestException("Staff name, designation, role, and phone are required");
        }
        Staff st = new Staff();
        st.setStaffCode(generateStaffCode());
        st.setFullName(req.fullName().trim());
        st.setDesignation(req.designation().trim());
        st.setStaffRole(req.staffRole().trim().toUpperCase());
        if (req.departmentId() != null) {
            st.setDepartment(departmentRepository.findById(req.departmentId())
                    .orElseThrow(() -> new ResourceNotFoundException("Department not found")));
        }
        st.setPhone(req.phone().trim());
        st.setEmail(req.email());
        st.setShift(req.shift() != null ? req.shift() : "DAY");
        st.setJoinDate(req.joinDate() != null ? req.joinDate() : LocalDate.now());
        st.setActive(req.active() == null || req.active());

        if (req.username() != null && !req.username().isBlank() && req.password() != null && !req.password().isBlank()) {
            if (userRepository.existsByUsername(req.username().trim())) {
                throw new ConflictException("Username already exists");
            }
            RoleName rn;
            try {
                rn = RoleName.valueOf(st.getStaffRole());
            } catch (IllegalArgumentException e) {
                throw new BadRequestException("Staff role must match a valid system role (RECEPTIONIST, NURSE, PHARMACIST, LAB_TECH, ADMIN)");
            }
            Role role = roleRepository.findByName(rn).orElseThrow(() -> new ResourceNotFoundException("Role not found"));
            User u = new User();
            u.setUsername(req.username().trim());
            u.setEmail(req.email() != null && !req.email().isBlank() ? req.email().trim().toLowerCase() : req.username().trim() + "@medicare.local");
            u.setPasswordHash(passwordEncoder.encode(req.password()));
            u.setFullName(st.getFullName());
            u.setPhone(st.getPhone());
            u.setRole(role);
            u.setActive(st.isActive());
            u = userRepository.save(u);
            st.setUser(u);
        }

        st = staffRepository.save(st);
        auditService.log("CREATE_STAFF", "STAFF", st.getStaffCode(), "Added staff member " + st.getFullName());
        return toStaffDto(st);
    }

    @Transactional
    public StaffDto updateStaff(Long id, StaffRequest req) {
        Staff st = staffRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Staff member not found"));
        st.setFullName(req.fullName().trim());
        st.setDesignation(req.designation().trim());
        st.setStaffRole(req.staffRole().trim().toUpperCase());
        if (req.departmentId() != null) {
            st.setDepartment(departmentRepository.findById(req.departmentId())
                    .orElseThrow(() -> new ResourceNotFoundException("Department not found")));
        } else {
            st.setDepartment(null);
        }
        st.setPhone(req.phone().trim());
        st.setEmail(req.email());
        if (req.shift() != null) st.setShift(req.shift());
        if (req.joinDate() != null) st.setJoinDate(req.joinDate());
        if (req.active() != null) {
            st.setActive(req.active());
            if (st.getUser() != null) {
                st.getUser().setActive(req.active());
                userRepository.save(st.getUser());
            }
        }
        st = staffRepository.save(st);
        auditService.log("UPDATE_STAFF", "STAFF", st.getStaffCode(), "Updated staff member " + st.getFullName());
        return toStaffDto(st);
    }

    private String generateStaffCode() {
        int year = LocalDate.now().getYear();
        long seq = staffRepository.count() + 1;
        String code;
        do {
            code = String.format("STF-%d-%04d", year, seq++);
        } while (staffRepository.existsByStaffCode(code));
        return code;
    }

    private DepartmentDto toDepartmentDto(Department d) {
        return new DepartmentDto(d.getId(), d.getName(), d.getCode(), d.getDescription(), d.getHeadDoctorName(), d.getLocation(), d.getPhone(), d.isActive());
    }

    private HospitalServiceDto toServiceDto(HospitalService s) {
        return new HospitalServiceDto(
                s.getId(), s.getCode(), s.getName(), s.getCategory(),
                s.getDepartment() != null ? s.getDepartment().getId() : null,
                s.getDepartment() != null ? s.getDepartment().getName() : null,
                s.getUnitPrice(), s.getDescription(), s.isActive()
        );
    }

    private StaffDto toStaffDto(Staff s) {
        return new StaffDto(
                s.getId(), s.getStaffCode(),
                s.getUser() != null ? s.getUser().getId() : null,
                s.getDepartment() != null ? s.getDepartment().getId() : null,
                s.getDepartment() != null ? s.getDepartment().getName() : null,
                s.getFullName(), s.getDesignation(), s.getStaffRole(), s.getPhone(), s.getEmail(),
                s.getShift(), s.getJoinDate(), s.isActive()
        );
    }
}

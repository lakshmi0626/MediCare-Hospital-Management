package com.medicare.service;

import com.medicare.dto.AuthDtos.*;
import com.medicare.entity.*;
import com.medicare.exception.BadRequestException;
import com.medicare.exception.ConflictException;
import com.medicare.exception.ResourceNotFoundException;
import com.medicare.repository.*;
import com.medicare.security.JwtService;
import com.medicare.security.UserPrincipal;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
public class AuthService {
    private static final Logger log = LoggerFactory.getLogger(AuthService.class);

    private final AuthenticationManager authenticationManager;
    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final PatientRepository patientRepository;
    private final DoctorRepository doctorRepository;
    private final PasswordResetTokenRepository resetTokenRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final AuditService auditService;

    public AuthService(
            AuthenticationManager authenticationManager,
            UserRepository userRepository,
            RoleRepository roleRepository,
            PatientRepository patientRepository,
            DoctorRepository doctorRepository,
            PasswordResetTokenRepository resetTokenRepository,
            PasswordEncoder passwordEncoder,
            JwtService jwtService,
            AuditService auditService) {
        this.authenticationManager = authenticationManager;
        this.userRepository = userRepository;
        this.roleRepository = roleRepository;
        this.patientRepository = patientRepository;
        this.doctorRepository = doctorRepository;
        this.resetTokenRepository = resetTokenRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
        this.auditService = auditService;
    }

    @Transactional
    public AuthResponse login(LoginRequest request) {
        Authentication authentication = authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(request.username().trim(), request.password()));
        UserPrincipal principal = (UserPrincipal) authentication.getPrincipal();
        User user = userRepository.findById(principal.getId())
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
        user.setLastLoginAt(LocalDateTime.now());
        userRepository.save(user);

        String token = jwtService.generateToken(principal);
        auditService.logForUser(user.getId(), user.getUsername(), user.getRole().getName().name(),
                "LOGIN", "USER", user.getId().toString(), "User signed in successfully");
        return new AuthResponse(token, toUserSummary(user));
    }

    @Transactional
    public AuthResponse registerPatient(RegisterPatientRequest request) {
        if (userRepository.existsByUsername(request.username().trim())) {
            throw new ConflictException("Username is already taken");
        }
        if (userRepository.existsByEmail(request.email().trim().toLowerCase())) {
            throw new ConflictException("Email is already registered");
        }

        Role patientRole = roleRepository.findByName(RoleName.PATIENT)
                .orElseThrow(() -> new IllegalStateException("PATIENT role not initialized"));

        User user = new User();
        user.setUsername(request.username().trim());
        user.setEmail(request.email().trim().toLowerCase());
        user.setPasswordHash(passwordEncoder.encode(request.password()));
        user.setFullName(request.fullName().trim());
        user.setPhone(request.phone().trim());
        user.setRole(patientRole);
        user.setActive(true);
        user = userRepository.save(user);

        Patient patient = new Patient();
        patient.setUser(user);
        patient.setPatientCode(generatePatientCode());
        patient.setFullName(request.fullName().trim());
        patient.setDateOfBirth(request.dateOfBirth());
        patient.setGender(request.gender().trim());
        patient.setPhone(request.phone().trim());
        patient.setEmail(request.email().trim().toLowerCase());
        patient.setAddress(request.address());
        patient.setBloodGroup(request.bloodGroup());
        patient.setEmergencyContactName(request.emergencyContactName());
        patient.setEmergencyContactPhone(request.emergencyContactPhone());
        patient.setRegistrationDate(LocalDate.now());
        patientRepository.save(patient);

        UserPrincipal principal = new UserPrincipal(user);
        String token = jwtService.generateToken(principal);
        auditService.logForUser(user.getId(), user.getUsername(), RoleName.PATIENT.name(),
                "REGISTER_PATIENT", "PATIENT", patient.getPatientCode(), "Self-registered patient portal account");
        return new AuthResponse(token, toUserSummary(user));
    }

    @Transactional
    public Map<String, Object> forgotPassword(ForgotPasswordRequest request) {
        var userOpt = userRepository.findByEmail(request.email().trim().toLowerCase());
        if (userOpt.isPresent()) {
            User user = userOpt.get();
            PasswordResetToken prt = new PasswordResetToken();
            prt.setUser(user);
            prt.setToken(UUID.randomUUID().toString());
            prt.setExpiresAt(LocalDateTime.now().plusMinutes(30));
            resetTokenRepository.save(prt);
            log.info("Password reset token generated for user={}", user.getUsername());
            auditService.logForUser(user.getId(), user.getUsername(), user.getRole().getName().name(),
                    "FORGOT_PASSWORD_REQUEST", "USER", user.getId().toString(), "Generated 30-minute reset token");
        }
        return Map.of(
                "message", "If an account with that email exists, a password reset token has been generated. Configure SMTP in production to dispatch reset emails automatically."
        );
    }

    @Transactional
    public void resetPassword(ResetPasswordRequest request) {
        PasswordResetToken prt = resetTokenRepository.findByToken(request.token().trim())
                .orElseThrow(() -> new BadRequestException("Invalid password reset token"));
        if (prt.isUsed() || prt.getExpiresAt().isBefore(LocalDateTime.now())) {
            throw new BadRequestException("Password reset token has expired or already been used");
        }
        User user = prt.getUser();
        user.setPasswordHash(passwordEncoder.encode(request.newPassword()));
        userRepository.save(user);
        prt.setUsed(true);
        resetTokenRepository.save(prt);
        auditService.logForUser(user.getId(), user.getUsername(), user.getRole().getName().name(),
                "PASSWORD_RESET", "USER", user.getId().toString(), "Password reset via token");
    }

    public UserSummaryDto getCurrentUser(Long userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
        return toUserSummary(user);
    }

    @Transactional
    public UserSummaryDto updateProfile(Long userId, UpdateProfileRequest request) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
        String normalizedEmail = request.email().trim().toLowerCase();
        userRepository.findByEmail(normalizedEmail).ifPresent(existing -> {
            if (!existing.getId().equals(userId)) {
                throw new ConflictException("Email is already in use by another account");
            }
        });
        user.setFullName(request.fullName().trim());
        user.setEmail(normalizedEmail);
        user.setPhone(request.phone());
        user.setProfilePhotoUrl(request.profilePhotoUrl());
        userRepository.save(user);

        patientRepository.findByUserId(userId).ifPresent(patient -> {
            patient.setFullName(user.getFullName());
            patient.setEmail(user.getEmail());
            if (request.phone() != null) patient.setPhone(request.phone());
            patientRepository.save(patient);
        });

        auditService.log("UPDATE_PROFILE", "USER", userId.toString(), "Updated profile details");
        return toUserSummary(user);
    }

    @Transactional
    public void changePassword(Long userId, ChangePasswordRequest request) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
        if (!passwordEncoder.matches(request.currentPassword(), user.getPasswordHash())) {
            throw new BadRequestException("Current password is incorrect");
        }
        if (request.currentPassword().equals(request.newPassword())) {
            throw new BadRequestException("New password must be different from current password");
        }
        user.setPasswordHash(passwordEncoder.encode(request.newPassword()));
        userRepository.save(user);
        auditService.log("CHANGE_PASSWORD", "USER", userId.toString(), "Changed account password");
    }

    public List<UserSummaryDto> listAllUsers() {
        return userRepository.findAll().stream().map(this::toUserSummary).toList();
    }

    @Transactional
    public UserSummaryDto createUser(CreateUserRequest request) {
        if (userRepository.existsByUsername(request.username().trim())) {
            throw new ConflictException("Username already exists");
        }
        if (userRepository.existsByEmail(request.email().trim().toLowerCase())) {
            throw new ConflictException("Email already exists");
        }
        RoleName roleName;
        try {
            roleName = RoleName.valueOf(request.role().trim().toUpperCase());
        } catch (IllegalArgumentException e) {
            throw new BadRequestException("Invalid role: " + request.role());
        }
        Role role = roleRepository.findByName(roleName)
                .orElseThrow(() -> new ResourceNotFoundException("Role not found"));

        User user = new User();
        user.setUsername(request.username().trim());
        user.setEmail(request.email().trim().toLowerCase());
        user.setPasswordHash(passwordEncoder.encode(request.password()));
        user.setFullName(request.fullName().trim());
        user.setPhone(request.phone());
        user.setRole(role);
        user.setActive(true);
        user = userRepository.save(user);

        auditService.log("CREATE_USER", "USER", user.getId().toString(), "Created user " + user.getUsername() + " with role " + roleName);
        return toUserSummary(user);
    }

    @Transactional
    public UserSummaryDto toggleUserStatus(Long targetUserId, boolean active) {
        User user = userRepository.findById(targetUserId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
        user.setActive(active);
        userRepository.save(user);
        auditService.log(active ? "ACTIVATE_USER" : "DEACTIVATE_USER", "USER", targetUserId.toString(),
                "Set active=" + active + " for " + user.getUsername());
        return toUserSummary(user);
    }

    @Transactional
    public UserSummaryDto updateUserRole(Long targetUserId, String roleStr) {
        User user = userRepository.findById(targetUserId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
        RoleName roleName;
        try {
            roleName = RoleName.valueOf(roleStr.trim().toUpperCase());
        } catch (IllegalArgumentException e) {
            throw new BadRequestException("Invalid role: " + roleStr);
        }
        Role role = roleRepository.findByName(roleName)
                .orElseThrow(() -> new ResourceNotFoundException("Role not found"));
        user.setRole(role);
        userRepository.save(user);
        auditService.log("UPDATE_USER_ROLE", "USER", targetUserId.toString(), "Changed role to " + roleName);
        return toUserSummary(user);
    }

    public UserSummaryDto toUserSummary(User user) {
        Long patientId = patientRepository.findByUserId(user.getId()).map(Patient::getId).orElse(null);
        Long doctorId = doctorRepository.findByUserId(user.getId()).map(Doctor::getId).orElse(null);
        return new UserSummaryDto(
                user.getId(),
                user.getUsername(),
                user.getEmail(),
                user.getFullName(),
                user.getPhone(),
                user.getRole().getName().name(),
                user.isActive(),
                user.getProfilePhotoUrl(),
                patientId,
                doctorId,
                user.getLastLoginAt(),
                user.getCreatedAt()
        );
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
}

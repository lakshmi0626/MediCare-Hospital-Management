package com.medicare;

import com.medicare.dto.AuthDtos.ChangePasswordRequest;
import com.medicare.entity.Role;
import com.medicare.entity.RoleName;
import com.medicare.entity.User;
import com.medicare.exception.BadRequestException;
import com.medicare.exception.ResourceNotFoundException;
import com.medicare.repository.UserRepository;
import com.medicare.service.AuthService;
import com.medicare.service.AuditService;
import com.medicare.repository.AuditLogRepository;
import com.medicare.service.FileStorageService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import java.nio.file.Path;
import java.nio.file.Files;
import java.nio.file.LinkOption;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class SecurityAndExceptionUnitTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private AuthService authService;

    @Autowired
    private AuditService auditService;

    @Autowired
    private AuditLogRepository auditLogRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Test
    void auditLogTextFieldsAreBoundedToDatabaseColumnLengths() {
        auditService.logForUser(1L, "U".repeat(100), "R".repeat(60),
                "A".repeat(100), "E".repeat(100), "I".repeat(80), "details");

        var saved = auditLogRepository.findAll().stream()
                .filter(entry -> entry.getAction().startsWith("A"))
                .findFirst().orElseThrow();

        org.assertj.core.api.Assertions.assertThat(saved.getUsername()).hasSize(80);
        org.assertj.core.api.Assertions.assertThat(saved.getUserRole()).hasSize(40);
        org.assertj.core.api.Assertions.assertThat(saved.getAction()).hasSize(80);
        org.assertj.core.api.Assertions.assertThat(saved.getEntityType()).hasSize(80);
        org.assertj.core.api.Assertions.assertThat(saved.getEntityId()).hasSize(60);
    }

    @Test
    void securityHeadersAreIncludedOnPublicAndAuthenticatedEndpoints() throws Exception {
        mockMvc.perform(get("/api/hospital-settings"))
                .andExpect(status().isOk())
                .andExpect(header().string("X-Content-Type-Options", "nosniff"))
                .andExpect(header().string("X-Frame-Options", "DENY"))
                .andExpect(header().string("Referrer-Policy", "strict-origin-when-cross-origin"));
    }

    @Test
    void malformedJsonAndUnsupportedMethodsReturnStructuredErrors() throws Exception {
        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{invalid-json"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.message").value("Malformed or unreadable JSON request payload"));

        mockMvc.perform(delete("/api/auth/login"))
                .andExpect(status().isMethodNotAllowed())
                .andExpect(jsonPath("$.status").value(405));
    }

    @Test
    void fileStorageServiceRejectsInvalidFoldersAndTraversalPaths(@TempDir Path tempDir) {
        FileStorageService storage = new FileStorageService(tempDir.toString());
        MockMultipartFile pdf = new MockMultipartFile(
                "file", "report.pdf", "application/pdf", "%PDF-1.4 test".getBytes());

        assertThatThrownBy(() -> storage.store(pdf, "../outside"))
                .isInstanceOf(BadRequestException.class);

        assertThatThrownBy(() -> storage.store(pdf, "///"))
                .isInstanceOf(BadRequestException.class);

        assertThatThrownBy(() -> storage.loadAsResource(""))
                .isInstanceOf(BadRequestException.class);

        assertThatThrownBy(() -> storage.loadAsResource("../../etc/passwd"))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void changePasswordRejectsReusingSamePassword() {
        User admin = userRepository.findByUsername("admin").orElseThrow();
        assertThatThrownBy(() -> authService.changePassword(
                admin.getId(),
                new ChangePasswordRequest("Admin@123", "Admin@123")))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("different from current password");
    }
    @Test
    void refusesToLoadFilesThroughSymlinksOutsideStorageRoot(@TempDir Path tempDir) throws Exception {
        Path storageRoot = tempDir.resolve("uploads");
        Path outsideFile = tempDir.resolve("private.txt");
        Files.createDirectories(storageRoot);
        Files.writeString(outsideFile, "private content");
        Path link = storageRoot.resolve("outside-link.txt");
        try {
            Files.createSymbolicLink(link, outsideFile);
        } catch (UnsupportedOperationException | SecurityException ex) {
            return;
        }

        FileStorageService storage = new FileStorageService(storageRoot.toString());
        assertThatThrownBy(() -> storage.loadAsResource("outside-link.txt"))
                .isInstanceOf(ResourceNotFoundException.class);
    }

}

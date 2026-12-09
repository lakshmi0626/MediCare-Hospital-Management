package com.medicare;

import com.medicare.exception.BadRequestException;
import com.medicare.exception.ResourceNotFoundException;
import com.medicare.service.FileStorageService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.mock.web.MockMultipartFile;

import java.nio.file.Path;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class FileStorageServiceValidationTest {

    @TempDir
    Path temporaryDirectory;

    private FileStorageService fileStorageService;

    @BeforeEach
    void setUp() {
        fileStorageService = new FileStorageService(temporaryDirectory.toString());
    }

    @Test
    void storesAllowedFileAndLoadsItFromTheGeneratedRelativePath() throws Exception {
        MockMultipartFile upload = new MockMultipartFile(
                "file", "report.pdf", "application/pdf", "sample report".getBytes()
        );

        FileStorageService.StoredFile stored = fileStorageService.store(upload, "reports");

        assertThat(stored.originalName()).isEqualTo("report.pdf");
        assertThat(stored.relativePath()).startsWith("reports/");
        assertThat(stored.sizeBytes()).isEqualTo("sample report".length());
        assertThat(fileStorageService.loadAsResource(stored.relativePath()).exists()).isTrue();
    }

    @Test
    void rejectsEmptyUploads() {
        MockMultipartFile upload = new MockMultipartFile(
                "file", "empty.pdf", "application/pdf", new byte[0]
        );

        assertThatThrownBy(() -> fileStorageService.store(upload, "reports"))
                .isInstanceOf(BadRequestException.class);
    }

    @Test
    void rejectsUnsupportedExtensionsAndMismatchedContentTypes() {
        MockMultipartFile unsupported = new MockMultipartFile(
                "file", "payload.exe", "application/octet-stream", "content".getBytes()
        );
        MockMultipartFile mismatched = new MockMultipartFile(
                "file", "image.png", "application/pdf", "content".getBytes()
        );

        assertThatThrownBy(() -> fileStorageService.store(unsupported, "reports"))
                .isInstanceOf(BadRequestException.class);
        assertThatThrownBy(() -> fileStorageService.store(mismatched, "reports"))
                .isInstanceOf(BadRequestException.class);
    }

    @Test
    void rejectsUnsafeFolderNamesAndFileReferences() {
        MockMultipartFile upload = new MockMultipartFile(
                "file", "report.pdf", "application/pdf", "content".getBytes()
        );

        assertThatThrownBy(() -> fileStorageService.store(upload, "../outside"))
                .isInstanceOf(BadRequestException.class);
        assertThatThrownBy(() -> fileStorageService.loadAsResource("../outside/secret.txt"))
                .isInstanceOf(ResourceNotFoundException.class);
    }
}

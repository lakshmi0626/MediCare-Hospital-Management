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
                "file", "report.pdf", "application/pdf", "%PDF-1.7\\nsample report".getBytes()
        );

        FileStorageService.StoredFile stored = fileStorageService.store(upload, "reports");

        assertThat(stored.originalName()).isEqualTo("report.pdf");
        assertThat(stored.relativePath()).startsWith("reports/");
        assertThat(stored.sizeBytes()).isEqualTo(upload.getSize());
        assertThat(fileStorageService.loadAsResource(stored.relativePath()).exists()).isTrue();
    }

    @Test
    void stripsWindowsAndUnixPathComponentsFromOriginalFilename() {
        MockMultipartFile windowsUpload = new MockMultipartFile(
                "file", "C:\\\\private\\\\report.pdf", "application/pdf", "%PDF-1.7\\\\nsample".getBytes()
        );
        MockMultipartFile unixUpload = new MockMultipartFile(
                "file", "/private/report.pdf", "application/pdf", "%PDF-1.7\\\\nsample".getBytes()
        );

        assertThat(fileStorageService.store(windowsUpload, "reports").originalName()).isEqualTo("report.pdf");
        assertThat(fileStorageService.store(unixUpload, "reports").originalName()).isEqualTo("report.pdf");
    }

    @Test
    void rejectsUploadsLargerThanTenMegabytes() {
        byte[] oversizedContent = new byte[10 * 1024 * 1024 + 1];
        MockMultipartFile oversized = new MockMultipartFile(
                "file", "large.pdf", "application/pdf", oversizedContent
        );

        assertThatThrownBy(() -> fileStorageService.store(oversized, "reports"))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("10 MB");
    }

    @Test
    void rejectsFilenamesLongerThanTheSupportedLimit() {
        String longName = "a".repeat(177) + ".pdf";
        MockMultipartFile upload = new MockMultipartFile(
                "file", longName, "application/pdf", "%PDF-1.7\\\\nsample".getBytes()
        );

        assertThatThrownBy(() -> fileStorageService.store(upload, "reports"))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("180 characters");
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
    void rejectsFilesWhoseBytesDoNotMatchTheirDeclaredPdfType() {
        MockMultipartFile disguised = new MockMultipartFile(
                "file", "report.pdf", "application/pdf", "this is not a PDF".getBytes()
        );

        assertThatThrownBy(() -> fileStorageService.store(disguised, "reports"))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("content");
    }

    @Test
    void rejectsUnsafeFolderNamesAndFileReferences() {
        MockMultipartFile upload = new MockMultipartFile(
                "file", "report.pdf", "application/pdf", "%PDF-1.7\\\\ncontent".getBytes()
        );

        assertThatThrownBy(() -> fileStorageService.store(upload, "../outside"))
                .isInstanceOf(BadRequestException.class);
        assertThatThrownBy(() -> fileStorageService.loadAsResource("../outside/secret.txt"))
                .isInstanceOf(ResourceNotFoundException.class);
    }
}

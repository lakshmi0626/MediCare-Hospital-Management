package com.medicare.service;

import com.medicare.exception.BadRequestException;
import com.medicare.exception.ResourceNotFoundException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.Resource;
import org.springframework.core.io.UrlResource;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.net.MalformedURLException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.Set;
import java.util.UUID;

@Service
public class FileStorageService {
    private static final long MAX_FILE_BYTES = 10L * 1024L * 1024L;
    private static final Set<String> ALLOWED_EXTENSIONS = Set.of("pdf", "png", "jpg", "jpeg", "webp");
    private static final java.util.Map<String, String> CONTENT_TYPE_BY_EXTENSION = java.util.Map.of(
            "pdf", "application/pdf",
            "png", "image/png",
            "jpg", "image/jpeg",
            "jpeg", "image/jpeg",
            "webp", "image/webp"
    );

    private final Path rootUploadDir;

    public FileStorageService(@Value("${medicare.storage.upload-dir:./uploads}") String uploadDir) {
        this.rootUploadDir = Paths.get(uploadDir).toAbsolutePath().normalize();
        try {
            Files.createDirectories(this.rootUploadDir);
        } catch (IOException ex) {
            throw new IllegalStateException("Could not initialize upload storage directory", ex);
        }
    }

    public StoredFile store(MultipartFile file, String subFolder) {
        if (file == null || file.isEmpty()) {
            throw new BadRequestException("Uploaded file cannot be empty");
        }
        if (file.getSize() > MAX_FILE_BYTES) {
            throw new BadRequestException("File size exceeds 10 MB limit");
        }

        String rawOriginalName = file.getOriginalFilename() == null ? "document" : file.getOriginalFilename();
        int lastSeparator = Math.max(rawOriginalName.lastIndexOf('/'), rawOriginalName.lastIndexOf('\\\\'));
        String originalName = rawOriginalName.substring(lastSeparator + 1);
        if (originalName.isBlank()) {
            throw new BadRequestException("Uploaded filename must not be empty");
        }
        String sanitizedName = originalName.replaceAll("[^a-zA-Z0-9._-]", "_");
        if (sanitizedName.length() > 180) {
            throw new BadRequestException("Filename must not exceed 180 characters");
        }
        String ext = "";
        int dotIdx = sanitizedName.lastIndexOf('.');
        if (dotIdx > 0 && dotIdx < sanitizedName.length() - 1) {
            ext = sanitizedName.substring(dotIdx + 1).toLowerCase();
        }
        if (!ALLOWED_EXTENSIONS.contains(ext)) {
            throw new BadRequestException("Unsupported file type. Allowed: PDF, PNG, JPG, JPEG, WEBP");
        }

        String contentType = file.getContentType() == null
                ? "application/octet-stream"
                : file.getContentType().toLowerCase().trim();
        String expectedContentType = CONTENT_TYPE_BY_EXTENSION.get(ext);
        if (!expectedContentType.equals(contentType)) {
            throw new BadRequestException("File extension does not match its content type");
        }
        try {
            if (!hasExpectedFileSignature(ext, file.getBytes())) {
                throw new BadRequestException("Uploaded file content does not match its extension");
            }
        } catch (IOException ex) {
            throw new IllegalStateException("Could not inspect uploaded file content", ex);
        }

        if (subFolder == null || subFolder.isBlank()) {
            throw new BadRequestException("Storage folder must be specified");
        }
        if (subFolder.contains("..") || subFolder.contains("/") || subFolder.contains("\\")) {
            throw new BadRequestException("Invalid storage folder path");
        }
        String safeFolder = subFolder.replaceAll("[^a-zA-Z0-9_-]", "");
        if (safeFolder.isBlank()) {
            throw new BadRequestException("Invalid storage folder name");
        }
        Path targetDir = rootUploadDir.resolve(safeFolder).normalize();
        if (!targetDir.startsWith(rootUploadDir) || targetDir.equals(rootUploadDir)) {
            throw new BadRequestException("Invalid storage path");
        }

        try {
            Files.createDirectories(targetDir);
            Path realRoot = rootUploadDir.toRealPath();
            Path realTargetDir = targetDir.toRealPath();
            if (!realTargetDir.startsWith(realRoot) || realTargetDir.equals(realRoot)) {
                throw new BadRequestException("Storage folder resolves outside the upload directory");
            }
            String storedFileName = UUID.randomUUID() + "_" + sanitizedName;
            Path targetPath = targetDir.resolve(storedFileName).normalize();
            if (!targetPath.startsWith(targetDir)) {
                throw new BadRequestException("Invalid target filename");
            }
            Files.copy(file.getInputStream(), targetPath, StandardCopyOption.REPLACE_EXISTING);
            String relativePath = safeFolder + "/" + storedFileName;
            return new StoredFile(sanitizedName, relativePath, contentType, file.getSize());
        } catch (IOException ex) {
            throw new IllegalStateException("Failed to store uploaded file", ex);
        }
    }

    private boolean hasExpectedFileSignature(String extension, byte[] bytes) {
        return switch (extension) {
            case "pdf" -> startsWith(bytes, new byte[] {'%', 'P', 'D', 'F', '-'});
            case "png" -> startsWith(bytes, new byte[] {
                    (byte) 0x89, 'P', 'N', 'G', 0x0D, 0x0A, 0x1A, 0x0A
            });
            case "jpg", "jpeg" -> startsWith(bytes, new byte[] {(byte) 0xFF, (byte) 0xD8, (byte) 0xFF});
            case "webp" -> bytes.length >= 12
                    && startsWith(bytes, new byte[] {'R', 'I', 'F', 'F'})
                    && bytes[8] == 'W' && bytes[9] == 'E' && bytes[10] == 'B' && bytes[11] == 'P';
            default -> false;
        };
    }

    private boolean startsWith(byte[] value, byte[] prefix) {
        if (value.length < prefix.length) return false;
        for (int i = 0; i < prefix.length; i++) {
            if (value[i] != prefix[i]) return false;
        }
        return true;
    }

    public Resource loadAsResource(String relativePath) {
        if (relativePath == null || relativePath.isBlank()) {
            throw new BadRequestException("File path must not be empty");
        }
        try {
            Path realRoot = rootUploadDir.toRealPath();
            Path resolved = rootUploadDir.resolve(relativePath).normalize();
            if (!resolved.startsWith(rootUploadDir) || resolved.equals(rootUploadDir)) {
                throw new ResourceNotFoundException("Requested file not found");
            }
            Path realResolved = resolved.toRealPath();
            if (!realResolved.startsWith(realRoot) || Files.isDirectory(realResolved)) {
                throw new ResourceNotFoundException("Requested file not found");
            }
            return new UrlResource(realResolved.toUri());
        } catch (MalformedURLException ex) {
            throw new ResourceNotFoundException("Invalid file reference");
        } catch (IOException ex) {
            throw new ResourceNotFoundException("Requested file not found");
        }
    }

    public record StoredFile(String originalName, String relativePath, String contentType, long sizeBytes) {}
}

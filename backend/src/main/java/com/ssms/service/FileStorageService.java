package com.ssms.service;

import com.ssms.common.AppException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.Resource;
import org.springframework.core.io.UrlResource;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.*;
import java.util.Set;
import java.util.UUID;

@Service
public class FileStorageService {
    private static final Set<String> ALLOWED_EXTENSIONS = Set.of(
            "pdf", "png", "jpg", "jpeg", "webp", "doc", "docx", "xls", "xlsx", "csv", "ppt", "pptx", "txt"
    );

    private final Path rootDir;
    private final long maxSizeBytes;

    public FileStorageService(
            @Value("${app.storage.upload-dir:./uploads}") String uploadDir,
            @Value("${app.storage.max-size-bytes:10485760}") long maxSizeBytes
    ) {
        this.rootDir = Paths.get(uploadDir).toAbsolutePath().normalize();
        this.maxSizeBytes = maxSizeBytes;
        try {
            Files.createDirectories(this.rootDir);
        } catch (IOException e) {
            throw new IllegalStateException("Could not initialize upload directory", e);
        }
    }

    public StoredFile store(MultipartFile file, String folder) {
        if (file == null || file.isEmpty()) {
            throw AppException.badRequest("Uploaded file is empty");
        }
        if (file.getSize() > maxSizeBytes) {
            throw AppException.badRequest("File exceeds maximum allowed size (10MB)");
        }
        String original = file.getOriginalFilename() == null ? "file" : Paths.get(file.getOriginalFilename()).getFileName().toString();
        String ext = extractExtension(original);
        if (!ALLOWED_EXTENSIONS.contains(ext)) {
            throw AppException.badRequest("File type ." + ext + " is not permitted");
        }
        String safeFolder = folder.replaceAll("[^a-zA-Z0-9_-]", "");
        Path targetDir = rootDir.resolve(safeFolder).normalize();
        if (!targetDir.startsWith(rootDir)) {
            throw AppException.badRequest("Invalid upload folder");
        }
        String storedName = UUID.randomUUID() + "." + ext;
        try {
            Files.createDirectories(targetDir);
            Path targetFile = targetDir.resolve(storedName).normalize();
            if (!targetFile.startsWith(targetDir)) {
                throw AppException.badRequest("Invalid target file path");
            }
            Files.copy(file.getInputStream(), targetFile, StandardCopyOption.REPLACE_EXISTING);
            return new StoredFile(safeFolder + "/" + storedName, original, file.getSize(), file.getContentType());
        } catch (IOException e) {
            throw new IllegalStateException("Failed to store uploaded file", e);
        }
    }

    public Resource loadAsResource(String relativePath) {
        try {
            Path resolved = rootDir.resolve(relativePath).normalize();
            if (!resolved.startsWith(rootDir) || !Files.exists(resolved)) {
                throw AppException.notFound("File not found");
            }
            return new UrlResource(resolved.toUri());
        } catch (AppException e) {
            throw e;
        } catch (Exception e) {
            throw AppException.notFound("Could not load file");
        }
    }

    private String extractExtension(String filename) {
        int idx = filename.lastIndexOf('.');
        if (idx < 0 || idx == filename.length() - 1) return "";
        return filename.substring(idx + 1).toLowerCase();
    }

    public record StoredFile(String storagePath, String originalName, long sizeBytes, String contentType) {}
}

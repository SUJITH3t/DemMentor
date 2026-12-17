package com.denmentor.service;

import com.denmentor.config.AppProperties;
import com.denmentor.exception.ApiException;
import com.denmentor.exception.ResourceNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Set;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class PrivateFileStorageService {

    private static final Set<String> ALLOWED_TYPES = Set.of(
            "image/jpeg", "image/jpg", "image/png", "image/webp", "application/pdf"
    );

    private final AppProperties appProperties;

    public StoredFile store(UUID organizationId, UUID patientId, MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Uploaded file cannot be empty");
        }
        String contentType = file.getContentType();
        if (contentType == null || !ALLOWED_TYPES.contains(contentType.toLowerCase())) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Unsupported file type. Allowed: JPEG, PNG, WEBP, PDF");
        }

        String originalName = file.getOriginalFilename() == null ? "file" : Path.of(file.getOriginalFilename()).getFileName().toString();
        String ext = "";
        int dot = originalName.lastIndexOf('.');
        if (dot >= 0 && dot < originalName.length() - 1) {
            ext = originalName.substring(dot).replaceAll("[^a-zA-Z0-9.]", "");
        }

        String storageKey = organizationId + "/" + patientId + "/" + UUID.randomUUID() + ext;
        Path root = getRootPath();
        Path target = root.resolve(storageKey).normalize();
        if (!target.startsWith(root)) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Invalid file path");
        }

        try {
            Files.createDirectories(target.getParent());
            Files.write(target, file.getBytes());
            return new StoredFile(storageKey, originalName, contentType, file.getSize());
        } catch (IOException ex) {
            throw new ApiException(HttpStatus.INTERNAL_SERVER_ERROR, "Failed to store medical document securely");
        }
    }

    public byte[] load(String storageKey) {
        Path root = getRootPath();
        Path target = root.resolve(storageKey).normalize();
        if (!target.startsWith(root) || !Files.exists(target)) {
            throw new ResourceNotFoundException("Stored document not found");
        }
        try {
            return Files.readAllBytes(target);
        } catch (IOException ex) {
            throw new ApiException(HttpStatus.INTERNAL_SERVER_ERROR, "Failed reading stored document");
        }
    }

    private Path getRootPath() {
        return Paths.get(appProperties.getStorage().getLocalPath()).toAbsolutePath().normalize();
    }

    public record StoredFile(String storageKey, String originalFileName, String contentType, long fileSizeBytes) {}
}


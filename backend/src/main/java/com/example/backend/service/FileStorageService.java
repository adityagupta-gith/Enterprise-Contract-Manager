package com.example.backend.service;

import com.example.backend.exception.BadRequestException;
import com.example.backend.exception.FileStorageException;
import com.example.backend.exception.ResourceNotFoundException;
import java.io.IOException;
import java.net.MalformedURLException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.Resource;
import org.springframework.core.io.UrlResource;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

@Service
public class FileStorageService {

    private static final String PDF_CONTENT_TYPE = "application/pdf";
    private static final String DOCX_CONTENT_TYPE =
            "application/vnd.openxmlformats-officedocument.wordprocessingml.document";
    private static final Set<String> ALLOWED_CONTENT_TYPES = Set.of(
            PDF_CONTENT_TYPE,
            DOCX_CONTENT_TYPE,
            "application/octet-stream"
    );

    private final Path uploadRoot;

    public FileStorageService(@Value("${app.storage.upload-dir:./uploads}") String uploadDir) {
        this.uploadRoot = Paths.get(uploadDir).toAbsolutePath().normalize();
        try {
            Files.createDirectories(this.uploadRoot);
        } catch (IOException ex) {
            throw new FileStorageException("Could not initialize upload directory", ex);
        }
    }

    public StoredFile storeFile(MultipartFile file, Long contractId) {
        if (file == null || file.isEmpty()) {
            throw new BadRequestException("Uploaded file must not be empty");
        }

        String originalName = StringUtils.cleanPath(
                file.getOriginalFilename() != null ? file.getOriginalFilename() : "document");
        if (originalName.contains("..")) {
            throw new BadRequestException("Invalid filename: " + originalName);
        }

        String lowerName = originalName.toLowerCase(Locale.ROOT);
        if (!lowerName.endsWith(".pdf") && !lowerName.endsWith(".docx")) {
            throw new BadRequestException("Only PDF (.pdf) and DOCX (.docx) files are supported");
        }

        String contentType = file.getContentType();
        if (contentType != null && !ALLOWED_CONTENT_TYPES.contains(contentType.toLowerCase(Locale.ROOT))) {
            throw new BadRequestException("Unsupported file content type: " + contentType);
        }

        String resolvedContentType = lowerName.endsWith(".pdf") ? PDF_CONTENT_TYPE : DOCX_CONTENT_TYPE;
        String safeFileName = originalName.replaceAll("[^a-zA-Z0-9._-]", "_");
        String storedFileName = "contract_" + contractId + "_" + UUID.randomUUID() + "_" + safeFileName;

        Path targetLocation = this.uploadRoot.resolve(storedFileName).normalize();
        if (!targetLocation.startsWith(this.uploadRoot)) {
            throw new BadRequestException("Invalid target storage path");
        }

        try {
            Files.copy(file.getInputStream(), targetLocation, StandardCopyOption.REPLACE_EXISTING);
            return new StoredFile(
                    originalName,
                    storedFileName,
                    targetLocation.toString(),
                    resolvedContentType,
                    file.getSize()
            );
        } catch (IOException ex) {
            throw new FileStorageException("Failed to store file " + originalName, ex);
        }
    }

    public Resource loadAsResource(String storedFileName) {
        try {
            Path filePath = this.uploadRoot.resolve(storedFileName).normalize();
            if (!filePath.startsWith(this.uploadRoot)) {
                throw new BadRequestException("Invalid file path");
            }
            Resource resource = new UrlResource(filePath.toUri());
            if (!resource.exists() || !resource.isReadable()) {
                throw new ResourceNotFoundException("Document file not found: " + storedFileName);
            }
            return resource;
        } catch (MalformedURLException ex) {
            throw new FileStorageException("Invalid file URL for " + storedFileName, ex);
        }
    }

    public void deleteIfExists(String storedFileName) {
        if (storedFileName == null || storedFileName.isBlank()) {
            return;
        }
        try {
            Path filePath = this.uploadRoot.resolve(storedFileName).normalize();
            if (filePath.startsWith(this.uploadRoot)) {
                Files.deleteIfExists(filePath);
            }
        } catch (IOException ignored) {
        }
    }

    public record StoredFile(
            String originalFileName,
            String storedFileName,
            String filePath,
            String contentType,
            long fileSize) {
    }
}

package com.kuet.kuet_connect.service.impl;

import com.kuet.kuet_connect.exception.BadRequestException;
import com.kuet.kuet_connect.exception.ResourceNotFoundException;
import com.kuet.kuet_connect.service.ResumeStorageService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.Resource;
import org.springframework.core.io.UrlResource;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.net.MalformedURLException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.Locale;
import java.util.UUID;

@Service
public class LocalResumeStorageServiceImpl implements ResumeStorageService {

    private static final byte[] PDF_SIGNATURE = new byte[]{0x25, 0x50, 0x44, 0x46}; // %PDF

    private final Path rootLocation;

    public LocalResumeStorageServiceImpl(@Value("${app.upload.resume-dir:./uploads/resumes}") String resumeDir) {
        this.rootLocation = Paths.get(resumeDir).toAbsolutePath().normalize();
    }

    @Override
    public StoredResume store(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new BadRequestException("Resume PDF file is required.");
        }

        if (file.getSize() > MAX_RESUME_SIZE_BYTES) {
            throw new BadRequestException("Resume file size must not exceed 2 MB.");
        }

        String originalFilename = sanitizeFilename(file.getOriginalFilename());
        if (!originalFilename.toLowerCase(Locale.ROOT).endsWith(".pdf")) {
            throw new BadRequestException("Only PDF files (.pdf) are allowed.");
        }

        String contentType = file.getContentType();
        if (contentType == null || !contentType.equalsIgnoreCase("application/pdf")) {
            throw new BadRequestException("Invalid file content type. Only application/pdf is allowed.");
        }

        validatePdfSignature(file);

        String storedFileName = UUID.randomUUID() + ".pdf";
        try {
            Files.createDirectories(rootLocation);
            Path destination = rootLocation.resolve(storedFileName).normalize();
            if (!destination.startsWith(rootLocation)) {
                throw new BadRequestException("Invalid storage path.");
            }
            try (InputStream inputStream = file.getInputStream()) {
                Files.copy(inputStream, destination, StandardCopyOption.REPLACE_EXISTING);
            }
            return new StoredResume(originalFilename, storedFileName, file.getSize());
        } catch (IOException ex) {
            throw new IllegalStateException("Failed to store resume file.", ex);
        }
    }

    @Override
    public Resource loadAsResource(String storedFileName) {
        if (storedFileName == null || storedFileName.isBlank()) {
            throw new ResourceNotFoundException("Resume file not found.");
        }
        try {
            Path filePath = rootLocation.resolve(storedFileName).normalize();
            if (!filePath.startsWith(rootLocation) || !Files.exists(filePath) || !Files.isRegularFile(filePath) || !Files.isReadable(filePath)) {
                throw new ResourceNotFoundException("Resume file not found.");
            }
            Resource resource = new UrlResource(filePath.toUri());
            if (!resource.exists() || !resource.isReadable()) {
                throw new ResourceNotFoundException("Resume file not found.");
            }
            return resource;
        } catch (MalformedURLException ex) {
            throw new ResourceNotFoundException("Resume file not found.");
        }
    }

    @Override
    public void deleteSilently(String storedFileName) {
        if (storedFileName == null || storedFileName.isBlank()) {
            return;
        }
        try {
            Path filePath = rootLocation.resolve(storedFileName).normalize();
            if (filePath.startsWith(rootLocation)) {
                Files.deleteIfExists(filePath);
            }
        } catch (IOException ignored) {
            // Best-effort cleanup
        }
    }

    private String sanitizeFilename(String rawFilename) {
        if (rawFilename == null || rawFilename.isBlank()) {
            throw new BadRequestException("Resume filename is missing.");
        }
        String cleaned = StringUtils.cleanPath(rawFilename);
        int lastSlash = Math.max(cleaned.lastIndexOf('/'), cleaned.lastIndexOf('\\'));
        String baseName = lastSlash >= 0 ? cleaned.substring(lastSlash + 1) : cleaned;
        baseName = baseName.replaceAll("[^a-zA-Z0-9._-]", "_");
        if (baseName.isBlank()) {
            throw new BadRequestException("Invalid resume filename.");
        }
        return baseName;
    }

    private void validatePdfSignature(MultipartFile file) {
        try (InputStream is = file.getInputStream()) {
            byte[] header = new byte[PDF_SIGNATURE.length];
            int bytesRead = is.readNBytes(header, 0, PDF_SIGNATURE.length);
            if (bytesRead < PDF_SIGNATURE.length) {
                throw new BadRequestException("Invalid PDF file.");
            }
            for (int i = 0; i < PDF_SIGNATURE.length; i++) {
                if (header[i] != PDF_SIGNATURE[i]) {
                    throw new BadRequestException("File does not have a valid PDF signature.");
                }
            }
        } catch (IOException ex) {
            throw new BadRequestException("Unable to read uploaded resume file.");
        }
    }
}


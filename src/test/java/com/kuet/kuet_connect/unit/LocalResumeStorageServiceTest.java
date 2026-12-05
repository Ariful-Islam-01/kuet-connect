package com.kuet.kuet_connect.unit;

import com.kuet.kuet_connect.exception.BadRequestException;
import com.kuet.kuet_connect.exception.ResourceNotFoundException;
import com.kuet.kuet_connect.service.ResumeStorageService;
import com.kuet.kuet_connect.service.impl.LocalResumeStorageServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.core.io.Resource;
import org.springframework.mock.web.MockMultipartFile;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

class LocalResumeStorageServiceTest {

    @TempDir
    Path tempDir;

    private LocalResumeStorageServiceImpl storageService;

    @BeforeEach
    void setUp() {
        storageService = new LocalResumeStorageServiceImpl(tempDir.toString());
    }

    private byte[] validPdfBytes() {
        return "%PDF-1.4\n1 0 obj\n<<>>\nendobj\n%%EOF".getBytes();
    }

    @Test
    @DisplayName("Valid PDF within 2 MiB is stored with UUID filename and can be loaded")
    void storeAndLoadValidPdf() {
        MockMultipartFile file = new MockMultipartFile(
                "resume", "my resume (final).pdf", "application/pdf", validPdfBytes());

        ResumeStorageService.StoredResume stored = storageService.store(file);

        assertNotNull(stored.storedFileName());
        assertTrue(stored.storedFileName().endsWith(".pdf"));
        assertNotEquals("my resume (final).pdf", stored.storedFileName());
        assertTrue(Files.exists(tempDir.resolve(stored.storedFileName())));

        Resource resource = storageService.loadAsResource(stored.storedFileName());
        assertTrue(resource.exists());
        assertTrue(resource.isReadable());

        storageService.deleteSilently(stored.storedFileName());
        assertFalse(Files.exists(tempDir.resolve(stored.storedFileName())));
    }

    @Test
    @DisplayName("Null or empty file is rejected")
    void rejectNullOrEmptyFile() {
        assertThrows(BadRequestException.class, () -> storageService.store(null));

        MockMultipartFile empty = new MockMultipartFile("resume", "empty.pdf", "application/pdf", new byte[0]);
        assertThrows(BadRequestException.class, () -> storageService.store(empty));
    }

    @Test
    @DisplayName("File exceeding 2 MiB is rejected")
    void rejectOversizedFile() {
        byte[] oversized = new byte[(int) ResumeStorageService.MAX_RESUME_SIZE_BYTES + 1];
        System.arraycopy(validPdfBytes(), 0, oversized, 0, 8);

        MockMultipartFile file = new MockMultipartFile("resume", "big.pdf", "application/pdf", oversized);
        assertThrows(BadRequestException.class, () -> storageService.store(file));
    }

    @Test
    @DisplayName("Non-PDF extension is rejected")
    void rejectNonPdfExtension() {
        MockMultipartFile file = new MockMultipartFile("resume", "resume.docx", "application/pdf", validPdfBytes());
        assertThrows(BadRequestException.class, () -> storageService.store(file));
    }

    @Test
    @DisplayName("Non-application/pdf content type is rejected")
    void rejectInvalidContentType() {
        MockMultipartFile file = new MockMultipartFile("resume", "resume.pdf", "text/plain", validPdfBytes());
        assertThrows(BadRequestException.class, () -> storageService.store(file));
    }

    @Test
    @DisplayName("File without %PDF signature is rejected")
    void rejectInvalidPdfSignature() {
        MockMultipartFile fake = new MockMultipartFile("resume", "fake.pdf", "application/pdf", "NOT_A_PDF_FILE".getBytes());
        assertThrows(BadRequestException.class, () -> storageService.store(fake));
    }

    @Test
    @DisplayName("Path traversal and missing files throw ResourceNotFoundException")
    void rejectPathTraversalAndMissingFile() {
        assertThrows(ResourceNotFoundException.class, () -> storageService.loadAsResource("../application.properties"));
        assertThrows(ResourceNotFoundException.class, () -> storageService.loadAsResource("missing.pdf"));
    }
}


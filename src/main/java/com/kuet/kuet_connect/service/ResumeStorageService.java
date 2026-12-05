package com.kuet.kuet_connect.service;

import org.springframework.core.io.Resource;
import org.springframework.web.multipart.MultipartFile;

public interface ResumeStorageService {

    long MAX_RESUME_SIZE_BYTES = 2L * 1024 * 1024; // 2 MiB

    StoredResume store(MultipartFile file);

    Resource loadAsResource(String storedFileName);

    void deleteSilently(String storedFileName);

    record StoredResume(String sanitizedOriginalName, String storedFileName, long fileSize) {
    }
}


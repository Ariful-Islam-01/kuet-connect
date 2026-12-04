package com.kuet.kuet_connect.controller;

import com.kuet.kuet_connect.dto.ApplicationStatusUpdateDto;
import com.kuet.kuet_connect.dto.JobApplicationResponseDto;
import com.kuet.kuet_connect.service.JobApplicationService;
import jakarta.validation.Valid;
import org.springframework.core.io.Resource;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

@RestController
public class JobApplicationRestController {

    private final JobApplicationService jobApplicationService;

    public JobApplicationRestController(JobApplicationService jobApplicationService) {
        this.jobApplicationService = jobApplicationService;
    }

    @PostMapping(value = "/api/jobs/{jobId}/applications", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @PreAuthorize("hasRole('STUDENT')")
    public ResponseEntity<JobApplicationResponseDto> submitApplication(
            @PathVariable Long jobId,
            @RequestParam("coverLetter") String coverLetter,
            @RequestParam("resume") MultipartFile resume) {
        JobApplicationResponseDto created = jobApplicationService.submitApplication(jobId, coverLetter, resume);
        return ResponseEntity.status(HttpStatus.CREATED).body(created);
    }

    @GetMapping("/api/jobs/{jobId}/applications")
    @PreAuthorize("hasAnyRole('ALUMNI', 'ADMIN')")
    public ResponseEntity<Page<JobApplicationResponseDto>> getApplicationsForJob(
            @PathVariable Long jobId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {
        Pageable pageable = PageRequest.of(page, size);
        return ResponseEntity.ok(jobApplicationService.getApplicationsForJob(jobId, pageable));
    }

    @GetMapping("/api/applications/my")
    @PreAuthorize("hasRole('STUDENT')")
    public ResponseEntity<Page<JobApplicationResponseDto>> getMyApplications(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {
        Pageable pageable = PageRequest.of(page, size);
        return ResponseEntity.ok(jobApplicationService.getMyApplications(pageable));
    }

    @PatchMapping("/api/applications/{applicationId}/status")
    @PreAuthorize("hasAnyRole('ALUMNI', 'ADMIN')")
    public ResponseEntity<JobApplicationResponseDto> updateApplicationStatus(
            @PathVariable Long applicationId,
            @Valid @RequestBody ApplicationStatusUpdateDto dto) {
        return ResponseEntity.ok(jobApplicationService.updateApplicationStatus(applicationId, dto.getStatus()));
    }

    @GetMapping("/api/applications/{applicationId}/resume")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<Resource> downloadResume(@PathVariable Long applicationId) {
        JobApplicationService.ResumeDownload download = jobApplicationService.downloadResume(applicationId);
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_PDF);
        headers.setContentDisposition(ContentDisposition.attachment()
                .filename(download.originalFileName())
                .build());
        return ResponseEntity.ok()
                .headers(headers)
                .body(download.resource());
    }
}


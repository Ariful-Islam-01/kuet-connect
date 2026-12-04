package com.kuet.kuet_connect.service;

import com.kuet.kuet_connect.dto.JobApplicationResponseDto;
import com.kuet.kuet_connect.entity.enums.ApplicationStatus;
import org.springframework.core.io.Resource;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.web.multipart.MultipartFile;

public interface JobApplicationService {

    JobApplicationResponseDto submitApplication(Long jobId, String coverLetter, MultipartFile resumeFile);

    Page<JobApplicationResponseDto> getApplicationsForJob(Long jobId, Pageable pageable);

    Page<JobApplicationResponseDto> getMyApplications(Pageable pageable);

    boolean hasStudentApplied(Long jobId);

    JobApplicationResponseDto updateApplicationStatus(Long applicationId, ApplicationStatus newStatus);

    ResumeDownload downloadResume(Long applicationId);

    record ResumeDownload(Resource resource, String originalFileName) {
    }
}


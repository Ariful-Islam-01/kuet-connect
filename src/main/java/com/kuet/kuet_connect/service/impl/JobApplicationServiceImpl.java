package com.kuet.kuet_connect.service.impl;

import com.kuet.kuet_connect.dto.JobApplicationResponseDto;
import com.kuet.kuet_connect.entity.Job;
import com.kuet.kuet_connect.entity.JobApplication;
import com.kuet.kuet_connect.entity.User;
import com.kuet.kuet_connect.entity.enums.ApplicationStatus;
import com.kuet.kuet_connect.entity.enums.JobStatus;
import com.kuet.kuet_connect.event.JobApplicationStatusChangedEvent;
import com.kuet.kuet_connect.event.JobApplicationSubmittedEvent;
import com.kuet.kuet_connect.exception.BadRequestException;
import com.kuet.kuet_connect.exception.DuplicateApplicationException;
import com.kuet.kuet_connect.exception.ResourceNotFoundException;
import com.kuet.kuet_connect.repository.JobApplicationRepository;
import com.kuet.kuet_connect.repository.JobRepository;
import com.kuet.kuet_connect.repository.UserRepository;
import com.kuet.kuet_connect.security.SecurityUtils;
import com.kuet.kuet_connect.service.JobApplicationService;
import com.kuet.kuet_connect.service.ResumeStorageService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.core.io.Resource;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.time.LocalDate;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.Map;
import java.util.Set;

@Service
public class JobApplicationServiceImpl implements JobApplicationService {

    private static final Map<ApplicationStatus, Set<ApplicationStatus>> ALLOWED_TRANSITIONS = new EnumMap<>(ApplicationStatus.class);

    static {
        ALLOWED_TRANSITIONS.put(ApplicationStatus.PENDING, EnumSet.of(
                ApplicationStatus.REVIEWED, ApplicationStatus.SHORTLISTED, ApplicationStatus.ACCEPTED, ApplicationStatus.REJECTED));
        ALLOWED_TRANSITIONS.put(ApplicationStatus.REVIEWED, EnumSet.of(
                ApplicationStatus.SHORTLISTED, ApplicationStatus.ACCEPTED, ApplicationStatus.REJECTED));
        ALLOWED_TRANSITIONS.put(ApplicationStatus.SHORTLISTED, EnumSet.of(
                ApplicationStatus.ACCEPTED, ApplicationStatus.REJECTED));
        ALLOWED_TRANSITIONS.put(ApplicationStatus.ACCEPTED, EnumSet.noneOf(ApplicationStatus.class));
        ALLOWED_TRANSITIONS.put(ApplicationStatus.REJECTED, EnumSet.noneOf(ApplicationStatus.class));
    }

    private final JobApplicationRepository jobApplicationRepository;
    private final JobRepository jobRepository;
    private final UserRepository userRepository;
    private final ResumeStorageService resumeStorageService;
    private final SecurityUtils securityUtils;
    private ApplicationEventPublisher eventPublisher;

    public JobApplicationServiceImpl(JobApplicationRepository jobApplicationRepository,
                                     JobRepository jobRepository,
                                     UserRepository userRepository,
                                     ResumeStorageService resumeStorageService,
                                     SecurityUtils securityUtils) {
        this.jobApplicationRepository = jobApplicationRepository;
        this.jobRepository = jobRepository;
        this.userRepository = userRepository;
        this.resumeStorageService = resumeStorageService;
        this.securityUtils = securityUtils;
    }

    @Autowired(required = false)
    public void setEventPublisher(ApplicationEventPublisher eventPublisher) {
        this.eventPublisher = eventPublisher;
    }

    @Override
    @Transactional
    public JobApplicationResponseDto submitApplication(Long jobId, String coverLetter, MultipartFile resumeFile) {
        Long studentId = securityUtils.getCurrentUserId()
                .orElseThrow(() -> new AccessDeniedException("Authentication is required to apply."));

        if (!securityUtils.hasRole("STUDENT")) {
            throw new AccessDeniedException("Only students can apply for jobs.");
        }

        if (coverLetter == null || coverLetter.isBlank()) {
            throw new BadRequestException("Cover letter is required.");
        }

        Job job = jobRepository.findById(jobId)
                .orElseThrow(() -> new ResourceNotFoundException("Job not found with ID: " + jobId));

        if (job.getStatus() != JobStatus.OPEN) {
            throw new BadRequestException("This job posting is closed and no longer accepting applications.");
        }

        if (job.getApplicationDeadline() != null && job.getApplicationDeadline().isBefore(LocalDate.now())) {
            throw new BadRequestException("The application deadline for this job has passed.");
        }

        if (jobApplicationRepository.existsByJobIdAndStudentId(jobId, studentId)) {
            throw new DuplicateApplicationException("You have already applied for this job.");
        }

        User student = userRepository.findById(studentId)
                .orElseThrow(() -> new ResourceNotFoundException("Student not found with ID: " + studentId));

        ResumeStorageService.StoredResume stored = resumeStorageService.store(resumeFile);

        JobApplication application = new JobApplication();
        application.setJob(job);
        application.setStudent(student);
        application.setCoverLetter(coverLetter.trim());
        application.setResumeFileName(stored.sanitizedOriginalName());
        application.setResumeStoredName(stored.storedFileName());
        application.setResumeFileSize(stored.fileSize());
        application.setStatus(ApplicationStatus.PENDING);

        try {
            JobApplication saved = jobApplicationRepository.saveAndFlush(application);
            if (eventPublisher != null) {
                eventPublisher.publishEvent(new JobApplicationSubmittedEvent(job, student));
            }
            return JobApplicationResponseDto.fromEntity(saved);
        } catch (DataIntegrityViolationException ex) {
            resumeStorageService.deleteSilently(stored.storedFileName());
            throw new DuplicateApplicationException("You have already applied for this job.");
        } catch (RuntimeException ex) {
            resumeStorageService.deleteSilently(stored.storedFileName());
            throw ex;
        }
    }

    @Override
    @Transactional(readOnly = true)
    public Page<JobApplicationResponseDto> getApplicationsForJob(Long jobId, Pageable pageable) {
        Job job = jobRepository.findById(jobId)
                .orElseThrow(() -> new ResourceNotFoundException("Job not found with ID: " + jobId));

        verifyJobOwnerOrAdmin(job);

        return jobApplicationRepository.findByJobIdOrderByAppliedAtDesc(jobId, pageable)
                .map(JobApplicationResponseDto::fromEntity);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<JobApplicationResponseDto> getMyApplications(Pageable pageable) {
        Long studentId = securityUtils.getCurrentUserId()
                .orElseThrow(() -> new AccessDeniedException("Authentication is required."));

        if (!securityUtils.hasRole("STUDENT")) {
            throw new AccessDeniedException("Only students can view their applications.");
        }

        return jobApplicationRepository.findByStudentIdOrderByAppliedAtDesc(studentId, pageable)
                .map(JobApplicationResponseDto::fromEntity);
    }

    @Override
    @Transactional(readOnly = true)
    public boolean hasStudentApplied(Long jobId) {
        if (!securityUtils.hasRole("STUDENT")) {
            return false;
        }
        return securityUtils.getCurrentUserId()
                .map(studentId -> jobApplicationRepository.existsByJobIdAndStudentId(jobId, studentId))
                .orElse(false);
    }

    @Override
    @Transactional
    public JobApplicationResponseDto updateApplicationStatus(Long applicationId, ApplicationStatus newStatus) {
        if (newStatus == null) {
            throw new BadRequestException("Application status is required.");
        }

        JobApplication application = jobApplicationRepository.findById(applicationId)
                .orElseThrow(() -> new ResourceNotFoundException("Application not found with ID: " + applicationId));

        verifyJobOwnerOrAdmin(application.getJob());

        ApplicationStatus currentStatus = application.getStatus();
        Set<ApplicationStatus> allowed = ALLOWED_TRANSITIONS.getOrDefault(currentStatus, EnumSet.noneOf(ApplicationStatus.class));
        if (!allowed.contains(newStatus)) {
            throw new BadRequestException(
                    "Invalid status transition from " + currentStatus + " to " + newStatus + ".");
        }

        application.setStatus(newStatus);
        JobApplication updated = jobApplicationRepository.save(application);
        if (eventPublisher != null) {
            eventPublisher.publishEvent(new JobApplicationStatusChangedEvent(
                    updated.getJob(), updated.getStudent(), newStatus));
        }
        return JobApplicationResponseDto.fromEntity(updated);
    }

    @Override
    @Transactional(readOnly = true)
    public ResumeDownload downloadResume(Long applicationId) {
        Long currentUserId = securityUtils.getCurrentUserId()
                .orElseThrow(() -> new AccessDeniedException("Authentication is required."));

        JobApplication application = jobApplicationRepository.findById(applicationId)
                .orElseThrow(() -> new ResourceNotFoundException("Application not found with ID: " + applicationId));

        boolean isAdmin = securityUtils.hasRole("ADMIN");
        boolean isApplicant = application.getStudent() != null && application.getStudent().getId().equals(currentUserId);
        boolean isJobOwner = application.getJob() != null
                && application.getJob().getPostedBy() != null
                && application.getJob().getPostedBy().getId().equals(currentUserId);

        if (!isAdmin && !isApplicant && !isJobOwner) {
            throw new AccessDeniedException("You are not authorized to download this resume.");
        }

        Resource resource = resumeStorageService.loadAsResource(application.getResumeStoredName());
        return new ResumeDownload(resource, application.getResumeFileName());
    }

    private void verifyJobOwnerOrAdmin(Job job) {
        Long currentUserId = securityUtils.getCurrentUserId()
                .orElseThrow(() -> new AccessDeniedException("Authentication is required."));

        boolean isAdmin = securityUtils.hasRole("ADMIN");
        boolean isOwner = job.getPostedBy() != null && job.getPostedBy().getId().equals(currentUserId);

        if (!isOwner && !isAdmin) {
            throw new AccessDeniedException("You are not authorized to manage applications for this job.");
        }
    }
}


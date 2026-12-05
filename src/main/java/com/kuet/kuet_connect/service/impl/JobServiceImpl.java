package com.kuet.kuet_connect.service.impl;

import com.kuet.kuet_connect.dto.JobRequestDto;
import com.kuet.kuet_connect.dto.JobResponseDto;
import com.kuet.kuet_connect.dto.JobSearchFilterDto;
import com.kuet.kuet_connect.entity.Job;
import com.kuet.kuet_connect.entity.User;
import com.kuet.kuet_connect.entity.enums.JobStatus;
import com.kuet.kuet_connect.exception.BadRequestException;
import com.kuet.kuet_connect.exception.ResourceNotFoundException;
import com.kuet.kuet_connect.repository.JobApplicationRepository;
import com.kuet.kuet_connect.repository.JobRepository;
import com.kuet.kuet_connect.repository.UserRepository;
import com.kuet.kuet_connect.security.SecurityUtils;
import com.kuet.kuet_connect.service.JobService;
import com.kuet.kuet_connect.service.strategy.JobSearchStrategyContext;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;

@Service
public class JobServiceImpl implements JobService {

    private final JobRepository jobRepository;
    private final JobApplicationRepository jobApplicationRepository;
    private final UserRepository userRepository;
    private final SecurityUtils securityUtils;
    private final JobSearchStrategyContext strategyContext;

    public JobServiceImpl(JobRepository jobRepository,
                          JobApplicationRepository jobApplicationRepository,
                          UserRepository userRepository,
                          SecurityUtils securityUtils,
                          JobSearchStrategyContext strategyContext) {
        this.jobRepository = jobRepository;
        this.jobApplicationRepository = jobApplicationRepository;
        this.userRepository = userRepository;
        this.securityUtils = securityUtils;
        this.strategyContext = strategyContext;
    }

    @Override
    @Transactional
    public JobResponseDto createJob(JobRequestDto dto) {
        Long currentUserId = securityUtils.getCurrentUserId()
                .orElseThrow(() -> new AccessDeniedException("Authentication is required to post a job."));

        if (!securityUtils.hasRole("ALUMNI") || !securityUtils.isCurrentAlumniVerified()) {
            throw new AccessDeniedException("Only verified alumni can create job postings.");
        }

        validateJobRequest(dto);

        User owner = userRepository.findById(currentUserId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found with ID: " + currentUserId));

        Job job = new Job();
        applyDtoToJob(job, dto);
        job.setStatus(JobStatus.OPEN);
        job.setPostedBy(owner);

        Job saved = jobRepository.save(job);
        return JobResponseDto.fromEntity(saved);
    }

    @Override
    @Transactional
    public JobResponseDto updateJob(Long id, JobRequestDto dto) {
        Job job = findJobOrThrow(id);
        verifyOwnerOrAdmin(job);
        validateJobRequest(dto);

        applyDtoToJob(job, dto);
        Job updated = jobRepository.save(job);
        return JobResponseDto.fromEntity(updated);
    }

    @Override
    @Transactional(readOnly = true)
    public JobResponseDto getJobById(Long id) {
        return JobResponseDto.fromEntity(findJobOrThrow(id));
    }

    @Override
    @Transactional(readOnly = true)
    public JobRequestDto getJobForEdit(Long id) {
        Job job = findJobOrThrow(id);
        verifyOwnerOrAdmin(job);

        JobRequestDto dto = new JobRequestDto();
        dto.setTitle(job.getTitle());
        dto.setDescription(job.getDescription());
        dto.setCompanyName(job.getCompanyName());
        dto.setLocation(job.getLocation());
        dto.setEmploymentType(job.getEmploymentType());
        dto.setSalaryInfo(job.getSalaryInfo());
        dto.setApplicationDeadline(job.getApplicationDeadline());
        return dto;
    }

    @Override
    @Transactional(readOnly = true)
    public Page<JobResponseDto> searchJobs(JobSearchFilterDto filter, Pageable pageable) {
        Specification<Job> spec = strategyContext.buildSpecification(filter);
        return jobRepository.findAll(spec, pageable).map(JobResponseDto::fromEntity);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<JobResponseDto> getMyPostedJobs(Pageable pageable) {
        Long currentUserId = securityUtils.getCurrentUserId()
                .orElseThrow(() -> new AccessDeniedException("Authentication is required."));

        if (!securityUtils.hasRole("ALUMNI")) {
            throw new AccessDeniedException("Only alumni can view their posted jobs.");
        }

        return jobRepository.findByPostedByIdOrderByCreatedAtDesc(currentUserId, pageable)
                .map(JobResponseDto::fromEntity);
    }

    @Override
    @Transactional
    public JobResponseDto closeJob(Long id) {
        Job job = findJobOrThrow(id);
        verifyOwnerOrAdmin(job);

        job.setStatus(JobStatus.CLOSED);
        Job saved = jobRepository.save(job);
        return JobResponseDto.fromEntity(saved);
    }

    @Override
    @Transactional
    public void deleteJob(Long id) {
        Job job = findJobOrThrow(id);
        verifyOwnerOrAdmin(job);

        if (jobApplicationRepository.existsByJobId(id)) {
            throw new BadRequestException("Cannot delete a job that already has applications. Close the job instead.");
        }

        try {
            jobRepository.delete(job);
            jobRepository.flush();
        } catch (DataIntegrityViolationException ex) {
            throw new BadRequestException("Cannot delete a job that already has applications. Close the job instead.");
        }
    }

    private Job findJobOrThrow(Long id) {
        return jobRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Job not found with ID: " + id));
    }

    private void verifyOwnerOrAdmin(Job job) {
        Long currentUserId = securityUtils.getCurrentUserId()
                .orElseThrow(() -> new AccessDeniedException("Authentication is required."));

        boolean isAdmin = securityUtils.hasRole("ADMIN");
        boolean isOwner = job.getPostedBy() != null && job.getPostedBy().getId().equals(currentUserId);

        if (!isOwner && !isAdmin) {
            throw new AccessDeniedException("You are not authorized to manage this job posting.");
        }
    }

    private void validateJobRequest(JobRequestDto dto) {
        if (dto == null) {
            throw new BadRequestException("Job details are required.");
        }
        if (dto.getTitle() == null || dto.getTitle().isBlank()) {
            throw new BadRequestException("Job title is required.");
        }
        if (dto.getDescription() == null || dto.getDescription().isBlank()) {
            throw new BadRequestException("Job description is required.");
        }
        if (dto.getCompanyName() == null || dto.getCompanyName().isBlank()) {
            throw new BadRequestException("Company name is required.");
        }
        if (dto.getLocation() == null || dto.getLocation().isBlank()) {
            throw new BadRequestException("Location is required.");
        }
        if (dto.getEmploymentType() == null) {
            throw new BadRequestException("Employment type is required.");
        }
        if (dto.getApplicationDeadline() == null) {
            throw new BadRequestException("Application deadline is required.");
        }
        if (dto.getApplicationDeadline().isBefore(LocalDate.now())) {
            throw new BadRequestException("Application deadline cannot be in the past.");
        }
    }

    private void applyDtoToJob(Job job, JobRequestDto dto) {
        job.setTitle(dto.getTitle().trim());
        job.setDescription(dto.getDescription().trim());
        job.setCompanyName(dto.getCompanyName().trim());
        job.setLocation(dto.getLocation().trim());
        job.setEmploymentType(dto.getEmploymentType());
        job.setSalaryInfo(dto.getSalaryInfo() != null && !dto.getSalaryInfo().isBlank() ? dto.getSalaryInfo().trim() : null);
        job.setApplicationDeadline(dto.getApplicationDeadline());
    }
}


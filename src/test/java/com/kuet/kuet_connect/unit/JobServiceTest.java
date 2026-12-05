package com.kuet.kuet_connect.unit;

import com.kuet.kuet_connect.dto.JobRequestDto;
import com.kuet.kuet_connect.dto.JobResponseDto;
import com.kuet.kuet_connect.entity.Job;
import com.kuet.kuet_connect.entity.User;
import com.kuet.kuet_connect.entity.enums.EmploymentType;
import com.kuet.kuet_connect.entity.enums.JobStatus;
import com.kuet.kuet_connect.exception.BadRequestException;
import com.kuet.kuet_connect.repository.JobApplicationRepository;
import com.kuet.kuet_connect.repository.JobRepository;
import com.kuet.kuet_connect.repository.UserRepository;
import com.kuet.kuet_connect.security.SecurityUtils;
import com.kuet.kuet_connect.service.impl.JobServiceImpl;
import com.kuet.kuet_connect.service.strategy.JobSearchStrategyContext;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.access.AccessDeniedException;

import java.time.LocalDate;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class JobServiceTest {

    @Mock
    private JobRepository jobRepository;

    @Mock
    private JobApplicationRepository jobApplicationRepository;

    @Mock
    private UserRepository userRepository;

    @Mock
    private SecurityUtils securityUtils;

    @Mock
    private JobSearchStrategyContext strategyContext;

    @InjectMocks
    private JobServiceImpl jobService;

    private User owner;
    private Job existingJob;
    private JobRequestDto validRequest;

    @BeforeEach
    void setUp() {
        owner = new User();
        owner.setId(10L);
        owner.setFullName("Verified Alumni");
        owner.setDepartment("CSE");

        existingJob = new Job();
        existingJob.setId(100L);
        existingJob.setTitle("Backend Developer");
        existingJob.setDescription("Spring Boot & PostgreSQL");
        existingJob.setCompanyName("TechCorp");
        existingJob.setLocation("Dhaka");
        existingJob.setEmploymentType(EmploymentType.FULL_TIME);
        existingJob.setApplicationDeadline(LocalDate.now().plusDays(14));
        existingJob.setStatus(JobStatus.OPEN);
        existingJob.setPostedBy(owner);

        validRequest = new JobRequestDto();
        validRequest.setTitle("Java Intern");
        validRequest.setDescription("Work on backend services");
        validRequest.setCompanyName("KUET Labs");
        validRequest.setLocation("Khulna");
        validRequest.setEmploymentType(EmploymentType.INTERNSHIP);
        validRequest.setSalaryInfo("15,000 BDT");
        validRequest.setApplicationDeadline(LocalDate.now().plusDays(10));
    }

    @Test
    @DisplayName("Verified alumni can create a job posting")
    void verifiedAlumniCanCreateJob() {
        when(securityUtils.getCurrentUserId()).thenReturn(Optional.of(10L));
        when(securityUtils.hasRole("ALUMNI")).thenReturn(true);
        when(securityUtils.isCurrentAlumniVerified()).thenReturn(true);
        when(userRepository.findById(10L)).thenReturn(Optional.of(owner));
        when(jobRepository.save(any(Job.class))).thenAnswer(inv -> {
            Job saved = inv.getArgument(0);
            saved.setId(1L);
            return saved;
        });

        JobResponseDto result = jobService.createJob(validRequest);

        assertNotNull(result);
        assertEquals(1L, result.getId());
        assertEquals("Java Intern", result.getTitle());
        assertEquals(JobStatus.OPEN, result.getStatus());
        assertEquals(10L, result.getPostedById());
        verify(jobRepository).save(any(Job.class));
    }

    @Test
    @DisplayName("Unverified alumni cannot create a job posting")
    void unverifiedAlumniCannotCreateJob() {
        when(securityUtils.getCurrentUserId()).thenReturn(Optional.of(10L));
        when(securityUtils.hasRole("ALUMNI")).thenReturn(true);
        when(securityUtils.isCurrentAlumniVerified()).thenReturn(false);

        assertThrows(AccessDeniedException.class, () -> jobService.createJob(validRequest));
        verify(jobRepository, never()).save(any());
    }

    @Test
    @DisplayName("Students cannot create a job posting")
    void studentCannotCreateJob() {
        when(securityUtils.getCurrentUserId()).thenReturn(Optional.of(20L));
        when(securityUtils.hasRole("ALUMNI")).thenReturn(false);

        assertThrows(AccessDeniedException.class, () -> jobService.createJob(validRequest));
        verify(jobRepository, never()).save(any());
    }

    @Test
    @DisplayName("Past application deadline is rejected")
    void pastDeadlineRejected() {
        when(securityUtils.getCurrentUserId()).thenReturn(Optional.of(10L));
        when(securityUtils.hasRole("ALUMNI")).thenReturn(true);
        when(securityUtils.isCurrentAlumniVerified()).thenReturn(true);

        validRequest.setApplicationDeadline(LocalDate.now().minusDays(1));

        assertThrows(BadRequestException.class, () -> jobService.createJob(validRequest));
        verify(jobRepository, never()).save(any());
    }

    @Test
    @DisplayName("Job owner can edit their job posting")
    void ownerCanEditJob() {
        when(jobRepository.findById(100L)).thenReturn(Optional.of(existingJob));
        when(securityUtils.getCurrentUserId()).thenReturn(Optional.of(10L));
        when(securityUtils.hasRole("ADMIN")).thenReturn(false);
        when(jobRepository.save(any(Job.class))).thenAnswer(inv -> inv.getArgument(0));

        JobResponseDto updated = jobService.updateJob(100L, validRequest);

        assertEquals("Java Intern", updated.getTitle());
        assertEquals("KUET Labs", updated.getCompanyName());
        verify(jobRepository).save(existingJob);
    }

    @Test
    @DisplayName("Non-owner alumni cannot edit another user's job posting")
    void nonOwnerCannotEditJob() {
        when(jobRepository.findById(100L)).thenReturn(Optional.of(existingJob));
        when(securityUtils.getCurrentUserId()).thenReturn(Optional.of(99L));
        when(securityUtils.hasRole("ADMIN")).thenReturn(false);

        assertThrows(AccessDeniedException.class, () -> jobService.updateJob(100L, validRequest));
        verify(jobRepository, never()).save(any());
    }

    @Test
    @DisplayName("Admin can manage (edit, close, delete) any job posting")
    void adminCanManageJobs() {
        when(jobRepository.findById(100L)).thenReturn(Optional.of(existingJob));
        when(securityUtils.getCurrentUserId()).thenReturn(Optional.of(1L));
        when(securityUtils.hasRole("ADMIN")).thenReturn(true);
        when(jobRepository.save(any(Job.class))).thenAnswer(inv -> inv.getArgument(0));

        JobResponseDto updated = jobService.updateJob(100L, validRequest);
        assertEquals("Java Intern", updated.getTitle());

        JobResponseDto closed = jobService.closeJob(100L);
        assertEquals(JobStatus.CLOSED, closed.getStatus());

        jobService.deleteJob(100L);
        verify(jobRepository).delete(existingJob);
    }

    @Test
    @DisplayName("Job owner can close their job posting")
    void ownerCanCloseJob() {
        when(jobRepository.findById(100L)).thenReturn(Optional.of(existingJob));
        when(securityUtils.getCurrentUserId()).thenReturn(Optional.of(10L));
        when(securityUtils.hasRole("ADMIN")).thenReturn(false);
        when(jobRepository.save(any(Job.class))).thenAnswer(inv -> inv.getArgument(0));

        JobResponseDto closed = jobService.closeJob(100L);

        assertEquals(JobStatus.CLOSED, closed.getStatus());
        verify(jobRepository).save(existingJob);
    }

    @Test
    @DisplayName("Job owner can delete their job posting when it has no applications")
    void ownerCanDeleteJob() {
        when(jobRepository.findById(100L)).thenReturn(Optional.of(existingJob));
        when(securityUtils.getCurrentUserId()).thenReturn(Optional.of(10L));
        when(securityUtils.hasRole("ADMIN")).thenReturn(false);
        when(jobApplicationRepository.existsByJobId(100L)).thenReturn(false);

        jobService.deleteJob(100L);

        verify(jobRepository).delete(existingJob);
        verify(jobRepository).flush();
    }

    @Test
    @DisplayName("Job with existing applications cannot be deleted")
    void jobWithApplicationsCannotBeDeleted() {
        when(jobRepository.findById(100L)).thenReturn(Optional.of(existingJob));
        when(securityUtils.getCurrentUserId()).thenReturn(Optional.of(10L));
        when(securityUtils.hasRole("ADMIN")).thenReturn(false);
        when(jobApplicationRepository.existsByJobId(100L)).thenReturn(true);

        assertThrows(BadRequestException.class, () -> jobService.deleteJob(100L));
        verify(jobRepository, never()).delete(any(Job.class));
    }
}


package com.kuet.kuet_connect.unit;

import com.kuet.kuet_connect.dto.JobApplicationResponseDto;
import com.kuet.kuet_connect.entity.Job;
import com.kuet.kuet_connect.entity.JobApplication;
import com.kuet.kuet_connect.entity.User;
import com.kuet.kuet_connect.entity.enums.ApplicationStatus;
import com.kuet.kuet_connect.entity.enums.EmploymentType;
import com.kuet.kuet_connect.entity.enums.JobStatus;
import com.kuet.kuet_connect.exception.BadRequestException;
import com.kuet.kuet_connect.exception.DuplicateApplicationException;
import com.kuet.kuet_connect.repository.JobApplicationRepository;
import com.kuet.kuet_connect.repository.JobRepository;
import com.kuet.kuet_connect.repository.UserRepository;
import com.kuet.kuet_connect.security.SecurityUtils;
import com.kuet.kuet_connect.service.JobApplicationService;
import com.kuet.kuet_connect.service.ResumeStorageService;
import com.kuet.kuet_connect.service.impl.JobApplicationServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.core.io.Resource;
import org.springframework.data.domain.PageRequest;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.access.AccessDeniedException;

import java.time.LocalDate;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class JobApplicationServiceTest {

    @Mock
    private JobApplicationRepository jobApplicationRepository;

    @Mock
    private JobRepository jobRepository;

    @Mock
    private UserRepository userRepository;

    @Mock
    private ResumeStorageService resumeStorageService;

    @Mock
    private SecurityUtils securityUtils;

    @InjectMocks
    private JobApplicationServiceImpl applicationService;

    private User owner;
    private User student;
    private Job openJob;
    private JobApplication existingApplication;
    private MockMultipartFile validPdf;

    @BeforeEach
    void setUp() {
        owner = new User();
        owner.setId(10L);
        owner.setFullName("Alumni Owner");

        student = new User();
        student.setId(20L);
        student.setFullName("Student Applicant");
        student.setDepartment("CSE");
        student.setStudentId("2107001");

        openJob = new Job();
        openJob.setId(100L);
        openJob.setTitle("Backend Engineer");
        openJob.setCompanyName("TechCo");
        openJob.setLocation("Dhaka");
        openJob.setEmploymentType(EmploymentType.FULL_TIME);
        openJob.setStatus(JobStatus.OPEN);
        openJob.setApplicationDeadline(LocalDate.now().plusDays(10));
        openJob.setPostedBy(owner);

        existingApplication = new JobApplication();
        existingApplication.setId(200L);
        existingApplication.setJob(openJob);
        existingApplication.setStudent(student);
        existingApplication.setCoverLetter("I am very interested.");
        existingApplication.setResumeFileName("cv.pdf");
        existingApplication.setResumeStoredName("uuid-cv.pdf");
        existingApplication.setResumeFileSize(1024L);
        existingApplication.setStatus(ApplicationStatus.PENDING);

        validPdf = new MockMultipartFile("resume", "cv.pdf", "application/pdf", "%PDF-1.4\n%%EOF".getBytes());
    }

    @Test
    @DisplayName("Student can submit an application successfully")
    void submitApplicationSuccess() {
        when(securityUtils.getCurrentUserId()).thenReturn(Optional.of(20L));
        when(securityUtils.hasRole("STUDENT")).thenReturn(true);
        when(jobRepository.findById(100L)).thenReturn(Optional.of(openJob));
        when(jobApplicationRepository.existsByJobIdAndStudentId(100L, 20L)).thenReturn(false);
        when(userRepository.findById(20L)).thenReturn(Optional.of(student));
        when(resumeStorageService.store(validPdf))
                .thenReturn(new ResumeStorageService.StoredResume("cv.pdf", "uuid-cv.pdf", 15L));
        when(jobApplicationRepository.saveAndFlush(any(JobApplication.class))).thenAnswer(inv -> {
            JobApplication app = inv.getArgument(0);
            app.setId(200L);
            return app;
        });

        JobApplicationResponseDto dto = applicationService.submitApplication(100L, "Strong Java skills", validPdf);

        assertNotNull(dto);
        assertEquals(200L, dto.getId());
        assertEquals(ApplicationStatus.PENDING, dto.getStatus());
        assertEquals("cv.pdf", dto.getResumeFileName());
        verify(jobApplicationRepository).saveAndFlush(any(JobApplication.class));
    }

    @Test
    @DisplayName("Duplicate application is rejected")
    void rejectDuplicateApplication() {
        when(securityUtils.getCurrentUserId()).thenReturn(Optional.of(20L));
        when(securityUtils.hasRole("STUDENT")).thenReturn(true);
        when(jobRepository.findById(100L)).thenReturn(Optional.of(openJob));
        when(jobApplicationRepository.existsByJobIdAndStudentId(100L, 20L)).thenReturn(true);

        assertThrows(DuplicateApplicationException.class,
                () -> applicationService.submitApplication(100L, "Cover letter", validPdf));
        verify(resumeStorageService, never()).store(any());
    }

    @Test
    @DisplayName("Applying to a closed job is rejected")
    void rejectClosedJobApplication() {
        openJob.setStatus(JobStatus.CLOSED);
        when(securityUtils.getCurrentUserId()).thenReturn(Optional.of(20L));
        when(securityUtils.hasRole("STUDENT")).thenReturn(true);
        when(jobRepository.findById(100L)).thenReturn(Optional.of(openJob));

        assertThrows(BadRequestException.class,
                () -> applicationService.submitApplication(100L, "Cover letter", validPdf));
    }

    @Test
    @DisplayName("Applying after deadline is rejected")
    void rejectExpiredJobApplication() {
        openJob.setApplicationDeadline(LocalDate.now().minusDays(1));
        when(securityUtils.getCurrentUserId()).thenReturn(Optional.of(20L));
        when(securityUtils.hasRole("STUDENT")).thenReturn(true);
        when(jobRepository.findById(100L)).thenReturn(Optional.of(openJob));

        assertThrows(BadRequestException.class,
                () -> applicationService.submitApplication(100L, "Cover letter", validPdf));
    }

    @Test
    @DisplayName("Non-student cannot submit an application")
    void rejectNonStudentApplication() {
        when(securityUtils.getCurrentUserId()).thenReturn(Optional.of(10L));
        when(securityUtils.hasRole("STUDENT")).thenReturn(false);

        assertThrows(AccessDeniedException.class,
                () -> applicationService.submitApplication(100L, "Cover letter", validPdf));
    }

    @Test
    @DisplayName("Missing cover letter or resume is rejected")
    void rejectMissingCoverLetterOrResume() {
        when(securityUtils.getCurrentUserId()).thenReturn(Optional.of(20L));
        when(securityUtils.hasRole("STUDENT")).thenReturn(true);

        assertThrows(BadRequestException.class,
                () -> applicationService.submitApplication(100L, "   ", validPdf));

        when(jobRepository.findById(100L)).thenReturn(Optional.of(openJob));
        when(jobApplicationRepository.existsByJobIdAndStudentId(100L, 20L)).thenReturn(false);
        when(userRepository.findById(20L)).thenReturn(Optional.of(student));
        when(resumeStorageService.store(null)).thenThrow(new BadRequestException("Resume PDF file is required."));

        assertThrows(BadRequestException.class,
                () -> applicationService.submitApplication(100L, "Valid cover letter", null));
    }

    @Test
    @DisplayName("Orphaned resume file is cleaned up if DB persistence fails")
    void orphanFileCleanedUpOnDbFailure() {
        when(securityUtils.getCurrentUserId()).thenReturn(Optional.of(20L));
        when(securityUtils.hasRole("STUDENT")).thenReturn(true);
        when(jobRepository.findById(100L)).thenReturn(Optional.of(openJob));
        when(jobApplicationRepository.existsByJobIdAndStudentId(100L, 20L)).thenReturn(false);
        when(userRepository.findById(20L)).thenReturn(Optional.of(student));
        when(resumeStorageService.store(validPdf))
                .thenReturn(new ResumeStorageService.StoredResume("cv.pdf", "orphan.pdf", 15L));
        when(jobApplicationRepository.saveAndFlush(any())).thenThrow(new RuntimeException("DB error"));

        assertThrows(RuntimeException.class,
                () -> applicationService.submitApplication(100L, "Valid cover letter", validPdf));
        verify(resumeStorageService).deleteSilently("orphan.pdf");
    }

    @Test
    @DisplayName("Valid application status transitions succeed")
    void validStatusTransitions() {
        when(jobApplicationRepository.findById(200L)).thenReturn(Optional.of(existingApplication));
        when(securityUtils.getCurrentUserId()).thenReturn(Optional.of(10L));
        when(securityUtils.hasRole("ADMIN")).thenReturn(false);
        when(jobApplicationRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        JobApplicationResponseDto reviewed = applicationService.updateApplicationStatus(200L, ApplicationStatus.REVIEWED);
        assertEquals(ApplicationStatus.REVIEWED, reviewed.getStatus());

        JobApplicationResponseDto shortlisted = applicationService.updateApplicationStatus(200L, ApplicationStatus.SHORTLISTED);
        assertEquals(ApplicationStatus.SHORTLISTED, shortlisted.getStatus());

        JobApplicationResponseDto accepted = applicationService.updateApplicationStatus(200L, ApplicationStatus.ACCEPTED);
        assertEquals(ApplicationStatus.ACCEPTED, accepted.getStatus());
    }

    @Test
    @DisplayName("Invalid status transitions (terminal or back to PENDING or self) are rejected")
    void invalidStatusTransitions() {
        when(jobApplicationRepository.findById(200L)).thenReturn(Optional.of(existingApplication));
        when(securityUtils.getCurrentUserId()).thenReturn(Optional.of(10L));
        when(securityUtils.hasRole("ADMIN")).thenReturn(false);

        // Self-transition
        assertThrows(BadRequestException.class,
                () -> applicationService.updateApplicationStatus(200L, ApplicationStatus.PENDING));

        // Back to PENDING from REVIEWED
        existingApplication.setStatus(ApplicationStatus.REVIEWED);
        assertThrows(BadRequestException.class,
                () -> applicationService.updateApplicationStatus(200L, ApplicationStatus.PENDING));

        // Terminal ACCEPTED -> REJECTED
        existingApplication.setStatus(ApplicationStatus.ACCEPTED);
        assertThrows(BadRequestException.class,
                () -> applicationService.updateApplicationStatus(200L, ApplicationStatus.REJECTED));

        // Terminal REJECTED -> ACCEPTED
        existingApplication.setStatus(ApplicationStatus.REJECTED);
        assertThrows(BadRequestException.class,
                () -> applicationService.updateApplicationStatus(200L, ApplicationStatus.ACCEPTED));
    }

    @Test
    @DisplayName("Unauthorized user cannot view job applications or download resume")
    void unauthorizedApplicationAndResumeAccess() {
        when(jobRepository.findById(100L)).thenReturn(Optional.of(openJob));
        when(securityUtils.getCurrentUserId()).thenReturn(Optional.of(99L));
        when(securityUtils.hasRole("ADMIN")).thenReturn(false);

        assertThrows(AccessDeniedException.class,
                () -> applicationService.getApplicationsForJob(100L, PageRequest.of(0, 10)));

        when(jobApplicationRepository.findById(200L)).thenReturn(Optional.of(existingApplication));
        assertThrows(AccessDeniedException.class,
                () -> applicationService.downloadResume(200L));
    }

    @Test
    @DisplayName("Applicant, job owner, and admin can download resume")
    void authorizedResumeDownload() {
        Resource dummyResource = new ByteArrayResource(new byte[]{1, 2, 3});
        when(jobApplicationRepository.findById(200L)).thenReturn(Optional.of(existingApplication));
        when(resumeStorageService.loadAsResource("uuid-cv.pdf")).thenReturn(dummyResource);

        // Applicant
        when(securityUtils.getCurrentUserId()).thenReturn(Optional.of(20L));
        when(securityUtils.hasRole("ADMIN")).thenReturn(false);
        JobApplicationService.ResumeDownload byStudent = applicationService.downloadResume(200L);
        assertEquals("cv.pdf", byStudent.originalFileName());

        // Job owner
        when(securityUtils.getCurrentUserId()).thenReturn(Optional.of(10L));
        JobApplicationService.ResumeDownload byOwner = applicationService.downloadResume(200L);
        assertEquals("cv.pdf", byOwner.originalFileName());

        // Admin
        when(securityUtils.getCurrentUserId()).thenReturn(Optional.of(1L));
        when(securityUtils.hasRole("ADMIN")).thenReturn(true);
        JobApplicationService.ResumeDownload byAdmin = applicationService.downloadResume(200L);
        assertEquals("cv.pdf", byAdmin.originalFileName());
    }
}


package com.kuet.kuet_connect.unit;

import com.kuet.kuet_connect.dto.JobApplicationResponseDto;
import com.kuet.kuet_connect.entity.Job;
import com.kuet.kuet_connect.entity.JobApplication;
import com.kuet.kuet_connect.entity.User;
import com.kuet.kuet_connect.entity.enums.ApplicationStatus;
import com.kuet.kuet_connect.exception.BadRequestException;
import com.kuet.kuet_connect.repository.JobApplicationRepository;
import com.kuet.kuet_connect.repository.JobRepository;
import com.kuet.kuet_connect.repository.UserRepository;
import com.kuet.kuet_connect.security.SecurityUtils;
import com.kuet.kuet_connect.service.ResumeStorageService;
import com.kuet.kuet_connect.service.impl.JobApplicationServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.junit.jupiter.api.extension.ExtendWith;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class JobApplicationStatusTransitionTest {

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

    private JobApplication application;

    @BeforeEach
    void setUp() {
        User owner = new User();
        owner.setId(10L);

        Job job = new Job();
        job.setId(100L);
        job.setPostedBy(owner);

        User student = new User();
        student.setId(20L);

        application = new JobApplication();
        application.setId(200L);
        application.setJob(job);
        application.setStudent(student);
        application.setCoverLetter("Cover letter");
        application.setResumeFileName("resume.pdf");
        application.setResumeStoredName("uuid.pdf");
        application.setResumeFileSize(1024L);

        when(jobApplicationRepository.findById(200L)).thenReturn(Optional.of(application));
        when(securityUtils.getCurrentUserId()).thenReturn(Optional.of(10L));
        when(securityUtils.hasRole("ADMIN")).thenReturn(false);
    }

    @ParameterizedTest(name = "Allowed transition: {0} -> {1}")
    @CsvSource({
            "PENDING, REVIEWED",
            "PENDING, SHORTLISTED",
            "PENDING, ACCEPTED",
            "PENDING, REJECTED",
            "REVIEWED, SHORTLISTED",
            "REVIEWED, ACCEPTED",
            "REVIEWED, REJECTED",
            "SHORTLISTED, ACCEPTED",
            "SHORTLISTED, REJECTED"
    })
    @DisplayName("All allowed application status transitions succeed")
    void allowedTransitionsSucceed(ApplicationStatus from, ApplicationStatus to) {
        application.setStatus(from);
        when(jobApplicationRepository.save(any(JobApplication.class))).thenAnswer(inv -> inv.getArgument(0));

        JobApplicationResponseDto result = applicationService.updateApplicationStatus(200L, to);

        assertEquals(to, result.getStatus());
        verify(jobApplicationRepository).save(application);
    }

    @ParameterizedTest(name = "Invalid transition: {0} -> {1}")
    @CsvSource({
            // Self-transitions
            "PENDING, PENDING",
            "REVIEWED, REVIEWED",
            "SHORTLISTED, SHORTLISTED",
            "ACCEPTED, ACCEPTED",
            "REJECTED, REJECTED",
            // Backward transitions
            "REVIEWED, PENDING",
            "SHORTLISTED, PENDING",
            "SHORTLISTED, REVIEWED",
            // Terminal ACCEPTED -> anything
            "ACCEPTED, PENDING",
            "ACCEPTED, REVIEWED",
            "ACCEPTED, SHORTLISTED",
            "ACCEPTED, REJECTED",
            // Terminal REJECTED -> anything
            "REJECTED, PENDING",
            "REJECTED, REVIEWED",
            "REJECTED, SHORTLISTED",
            "REJECTED, ACCEPTED"
    })
    @DisplayName("All invalid, backward, self, and terminal status transitions throw BadRequestException")
    void invalidTransitionsRejected(ApplicationStatus from, ApplicationStatus to) {
        application.setStatus(from);

        assertThrows(BadRequestException.class,
                () -> applicationService.updateApplicationStatus(200L, to));
        verify(jobApplicationRepository, never()).save(any());
    }
}


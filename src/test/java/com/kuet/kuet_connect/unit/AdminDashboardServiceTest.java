package com.kuet.kuet_connect.unit;

import com.kuet.kuet_connect.dto.AdminDashboardStatsDto;
import com.kuet.kuet_connect.dto.DepartmentAlumniAnalyticsDto;
import com.kuet.kuet_connect.dto.DepartmentAnalyticsResponseDto;
import com.kuet.kuet_connect.entity.enums.JobStatus;
import com.kuet.kuet_connect.entity.enums.PostStatus;
import com.kuet.kuet_connect.entity.enums.RoleType;
import com.kuet.kuet_connect.entity.enums.UserStatus;
import com.kuet.kuet_connect.entity.enums.VerificationStatus;
import com.kuet.kuet_connect.repository.AlumniProfileRepository;
import com.kuet.kuet_connect.repository.AlumniVerificationRequestRepository;
import com.kuet.kuet_connect.repository.AnnouncementRepository;
import com.kuet.kuet_connect.repository.EventRegistrationRepository;
import com.kuet.kuet_connect.repository.EventRepository;
import com.kuet.kuet_connect.repository.JobApplicationRepository;
import com.kuet.kuet_connect.repository.JobRepository;
import com.kuet.kuet_connect.repository.KnowledgePostRepository;
import com.kuet.kuet_connect.repository.UserRepository;
import com.kuet.kuet_connect.service.flyweight.DepartmentMetadataFlyweightFactory;
import com.kuet.kuet_connect.service.impl.AdminDashboardServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AdminDashboardServiceTest {

    @Mock
    private UserRepository userRepository;
    @Mock
    private AlumniProfileRepository alumniProfileRepository;
    @Mock
    private AlumniVerificationRequestRepository verificationRequestRepository;
    @Mock
    private JobRepository jobRepository;
    @Mock
    private JobApplicationRepository jobApplicationRepository;
    @Mock
    private EventRepository eventRepository;
    @Mock
    private EventRegistrationRepository eventRegistrationRepository;
    @Mock
    private AnnouncementRepository announcementRepository;
    @Mock
    private KnowledgePostRepository knowledgePostRepository;

    private DepartmentMetadataFlyweightFactory flyweightFactory;
    private AdminDashboardServiceImpl adminDashboardService;

    @BeforeEach
    void setUp() {
        flyweightFactory = new DepartmentMetadataFlyweightFactory();
        adminDashboardService = new AdminDashboardServiceImpl(
                userRepository,
                alumniProfileRepository,
                verificationRequestRepository,
                jobRepository,
                jobApplicationRepository,
                eventRepository,
                eventRegistrationRepository,
                announcementRepository,
                knowledgePostRepository,
                flyweightFactory
        );
    }

    @Test
    @DisplayName("getDashboardStats aggregates all platform counts accurately")
    void getDashboardStatsAggregatesAllCounts() {
        when(userRepository.count()).thenReturn(50L);
        when(userRepository.countByRoleName(RoleType.ROLE_STUDENT)).thenReturn(30L);
        when(userRepository.countByRoleName(RoleType.ROLE_ALUMNI)).thenReturn(18L);
        when(userRepository.countByRoleName(RoleType.ROLE_ADMIN)).thenReturn(2L);
        when(alumniProfileRepository.countByVerifiedTrue()).thenReturn(12L);
        when(alumniProfileRepository.countByVerifiedFalse()).thenReturn(6L);
        when(verificationRequestRepository.countByStatus(VerificationStatus.PENDING)).thenReturn(4L);
        when(userRepository.countByStatus(UserStatus.ACTIVE)).thenReturn(47L);
        when(userRepository.countByStatus(UserStatus.SUSPENDED)).thenReturn(3L);
        when(jobRepository.countByStatus(JobStatus.OPEN)).thenReturn(9L);
        when(jobRepository.countByStatus(JobStatus.CLOSED)).thenReturn(5L);
        when(jobApplicationRepository.count()).thenReturn(25L);
        when(eventRepository.count()).thenReturn(7L);
        when(eventRegistrationRepository.count()).thenReturn(42L);
        when(announcementRepository.countByStatus(PostStatus.PUBLISHED)).thenReturn(6L);
        when(knowledgePostRepository.countByStatus(PostStatus.PUBLISHED)).thenReturn(11L);

        AdminDashboardStatsDto stats = adminDashboardService.getDashboardStats();

        assertEquals(50L, stats.totalUsers());
        assertEquals(30L, stats.totalStudents());
        assertEquals(18L, stats.totalAlumni());
        assertEquals(2L, stats.totalAdmins());
        assertEquals(12L, stats.verifiedAlumni());
        assertEquals(6L, stats.unverifiedAlumni());
        assertEquals(4L, stats.pendingVerifications());
        assertEquals(47L, stats.activeUsers());
        assertEquals(3L, stats.suspendedUsers());
        assertEquals(9L, stats.openJobs());
        assertEquals(5L, stats.closedJobs());
        assertEquals(25L, stats.totalJobApplications());
        assertEquals(7L, stats.totalEvents());
        assertEquals(42L, stats.totalEventRegistrations());
        assertEquals(6L, stats.publishedAnnouncements());
        assertEquals(11L, stats.publishedKnowledgePosts());
    }

    @Test
    @DisplayName("getDepartmentAlumniAnalytics enriches aggregated counts with Flyweight metadata")
    void getDepartmentAlumniAnalyticsMapsFlyweightMetadata() {
        List<Object[]> rows = List.of(
                new Object[]{"CSE", 10L, 8L, 2L},
                new Object[]{"eee", 5L, 3L, 2L},
                new Object[]{null, 2L, 0L, 2L}
        );
        when(alumniProfileRepository.countAlumniByDepartment()).thenReturn(rows);

        DepartmentAnalyticsResponseDto response = adminDashboardService.getDepartmentAlumniAnalytics();

        assertEquals(17L, response.totalAlumni());
        assertEquals(11L, response.totalVerifiedAlumni());
        assertEquals(6L, response.totalUnverifiedAlumni());
        assertEquals(3, response.departments().size());

        DepartmentAlumniAnalyticsDto cse = response.departments().get(0);
        assertEquals("CSE", cse.departmentCode());
        assertEquals("Computer Science and Engineering", cse.departmentName());
        assertEquals(10L, cse.totalAlumni());
        assertEquals(8L, cse.verifiedAlumni());
        assertEquals(2L, cse.unverifiedAlumni());

        DepartmentAlumniAnalyticsDto unspecified = response.departments().get(2);
        assertEquals("UNSPECIFIED", unspecified.departmentCode());
        assertEquals("Unspecified Department", unspecified.departmentName());

        assertEquals(List.of("CSE", "EEE", "UNSPECIFIED"), response.chartLabels());
        assertEquals(List.of(10L, 5L, 2L), response.chartTotalCounts());
        assertEquals(List.of(8L, 3L, 0L), response.chartVerifiedCounts());
        assertEquals(List.of(2L, 2L, 2L), response.chartUnverifiedCounts());
        assertEquals(3, response.chartColors().size());
    }

    @Test
    @DisplayName("getDepartmentAlumniAnalytics handles empty database results cleanly")
    void getDepartmentAlumniAnalyticsHandlesEmptyResults() {
        when(alumniProfileRepository.countAlumniByDepartment()).thenReturn(List.of());

        DepartmentAnalyticsResponseDto response = adminDashboardService.getDepartmentAlumniAnalytics();

        assertNotNull(response);
        assertTrue(response.departments().isEmpty());
        assertEquals(0L, response.totalAlumni());
        assertEquals(0L, response.totalVerifiedAlumni());
        assertEquals(0L, response.totalUnverifiedAlumni());
        assertTrue(response.chartLabels().isEmpty());
        assertTrue(response.chartTotalCounts().isEmpty());
    }
}

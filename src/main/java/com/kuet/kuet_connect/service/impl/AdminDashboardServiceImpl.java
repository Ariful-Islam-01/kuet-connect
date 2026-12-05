package com.kuet.kuet_connect.service.impl;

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
import com.kuet.kuet_connect.service.AdminDashboardService;
import com.kuet.kuet_connect.service.flyweight.DepartmentMetadataFlyweight;
import com.kuet.kuet_connect.service.flyweight.DepartmentMetadataFlyweightFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;

@Service
@Transactional(readOnly = true)
public class AdminDashboardServiceImpl implements AdminDashboardService {

    private final UserRepository userRepository;
    private final AlumniProfileRepository alumniProfileRepository;
    private final AlumniVerificationRequestRepository verificationRequestRepository;
    private final JobRepository jobRepository;
    private final JobApplicationRepository jobApplicationRepository;
    private final EventRepository eventRepository;
    private final EventRegistrationRepository eventRegistrationRepository;
    private final AnnouncementRepository announcementRepository;
    private final KnowledgePostRepository knowledgePostRepository;
    private final DepartmentMetadataFlyweightFactory departmentFlyweightFactory;

    public AdminDashboardServiceImpl(UserRepository userRepository,
                                     AlumniProfileRepository alumniProfileRepository,
                                     AlumniVerificationRequestRepository verificationRequestRepository,
                                     JobRepository jobRepository,
                                     JobApplicationRepository jobApplicationRepository,
                                     EventRepository eventRepository,
                                     EventRegistrationRepository eventRegistrationRepository,
                                     AnnouncementRepository announcementRepository,
                                     KnowledgePostRepository knowledgePostRepository,
                                     DepartmentMetadataFlyweightFactory departmentFlyweightFactory) {
        this.userRepository = userRepository;
        this.alumniProfileRepository = alumniProfileRepository;
        this.verificationRequestRepository = verificationRequestRepository;
        this.jobRepository = jobRepository;
        this.jobApplicationRepository = jobApplicationRepository;
        this.eventRepository = eventRepository;
        this.eventRegistrationRepository = eventRegistrationRepository;
        this.announcementRepository = announcementRepository;
        this.knowledgePostRepository = knowledgePostRepository;
        this.departmentFlyweightFactory = departmentFlyweightFactory;
    }

    @Override
    public AdminDashboardStatsDto getDashboardStats() {
        return new AdminDashboardStatsDto(
                userRepository.count(),
                userRepository.countByRoleName(RoleType.ROLE_STUDENT),
                userRepository.countByRoleName(RoleType.ROLE_ALUMNI),
                userRepository.countByRoleName(RoleType.ROLE_ADMIN),
                alumniProfileRepository.countByVerifiedTrue(),
                alumniProfileRepository.countByVerifiedFalse(),
                verificationRequestRepository.countByStatus(VerificationStatus.PENDING),
                userRepository.countByStatus(UserStatus.ACTIVE),
                userRepository.countByStatus(UserStatus.SUSPENDED),
                jobRepository.countByStatus(JobStatus.OPEN),
                jobRepository.countByStatus(JobStatus.CLOSED),
                jobApplicationRepository.count(),
                eventRepository.count(),
                eventRegistrationRepository.count(),
                announcementRepository.countByStatus(PostStatus.PUBLISHED),
                knowledgePostRepository.countByStatus(PostStatus.PUBLISHED)
        );
    }

    @Override
    public DepartmentAnalyticsResponseDto getDepartmentAlumniAnalytics() {
        List<Object[]> rows = alumniProfileRepository.countAlumniByDepartment();
        if (rows == null || rows.isEmpty()) {
            return new DepartmentAnalyticsResponseDto(
                    List.of(), 0L, 0L, 0L,
                    List.of(), List.of(), List.of(), List.of(), List.of()
            );
        }

        List<DepartmentAlumniAnalyticsDto> departments = new ArrayList<>(rows.size());
        List<String> chartLabels = new ArrayList<>(rows.size());
        List<Long> chartTotalCounts = new ArrayList<>(rows.size());
        List<Long> chartVerifiedCounts = new ArrayList<>(rows.size());
        List<Long> chartUnverifiedCounts = new ArrayList<>(rows.size());
        List<String> chartColors = new ArrayList<>(rows.size());

        long totalAlumni = 0L;
        long totalVerified = 0L;
        long totalUnverified = 0L;

        for (Object[] row : rows) {
            String rawDepartment = row[0] != null ? row[0].toString() : null;
            long deptTotal = toLong(row[1]);
            long deptVerified = toLong(row[2]);
            long deptUnverified = toLong(row[3]);

            DepartmentMetadataFlyweight metadata = departmentFlyweightFactory.getDepartmentMetadata(rawDepartment);

            departments.add(new DepartmentAlumniAnalyticsDto(
                    metadata.getCode(),
                    metadata.getFullName(),
                    metadata.getFaculty(),
                    metadata.getChartColor(),
                    deptTotal,
                    deptVerified,
                    deptUnverified
            ));

            chartLabels.add(metadata.getCode());
            chartTotalCounts.add(deptTotal);
            chartVerifiedCounts.add(deptVerified);
            chartUnverifiedCounts.add(deptUnverified);
            chartColors.add(metadata.getChartColor());

            totalAlumni += deptTotal;
            totalVerified += deptVerified;
            totalUnverified += deptUnverified;
        }

        return new DepartmentAnalyticsResponseDto(
                List.copyOf(departments),
                totalAlumni,
                totalVerified,
                totalUnverified,
                List.copyOf(chartLabels),
                List.copyOf(chartTotalCounts),
                List.copyOf(chartVerifiedCounts),
                List.copyOf(chartUnverifiedCounts),
                List.copyOf(chartColors)
        );
    }

    private long toLong(Object value) {
        return value instanceof Number number ? number.longValue() : 0L;
    }
}

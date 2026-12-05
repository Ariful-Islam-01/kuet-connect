package com.kuet.kuet_connect.dto;

/**
 * Aggregated platform statistics for the Admin Dashboard.
 */
public record AdminDashboardStatsDto(
        long totalUsers,
        long totalStudents,
        long totalAlumni,
        long totalAdmins,
        long verifiedAlumni,
        long unverifiedAlumni,
        long pendingVerifications,
        long activeUsers,
        long suspendedUsers,
        long openJobs,
        long closedJobs,
        long totalJobApplications,
        long totalEvents,
        long totalEventRegistrations,
        long publishedAnnouncements,
        long publishedKnowledgePosts
) {
}

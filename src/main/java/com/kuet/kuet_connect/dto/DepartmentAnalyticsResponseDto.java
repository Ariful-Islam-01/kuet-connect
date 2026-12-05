package com.kuet.kuet_connect.dto;

import java.util.List;

/**
 * Chart.js-ready response payload for department-wise alumni analytics.
 */
public record DepartmentAnalyticsResponseDto(
        List<DepartmentAlumniAnalyticsDto> departments,
        long totalAlumni,
        long totalVerifiedAlumni,
        long totalUnverifiedAlumni,
        List<String> chartLabels,
        List<Long> chartTotalCounts,
        List<Long> chartVerifiedCounts,
        List<Long> chartUnverifiedCounts,
        List<String> chartColors
) {
}

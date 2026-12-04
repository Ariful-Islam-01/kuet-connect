package com.kuet.kuet_connect.dto;

/**
 * Per-department alumni breakdown combining intrinsic Flyweight metadata
 * with extrinsic aggregated alumni counts.
 */
public record DepartmentAlumniAnalyticsDto(
        String departmentCode,
        String departmentName,
        String faculty,
        String chartColor,
        long totalAlumni,
        long verifiedAlumni,
        long unverifiedAlumni
) {
}

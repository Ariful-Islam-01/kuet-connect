package com.kuet.kuet_connect.service;

import com.kuet.kuet_connect.dto.AdminDashboardStatsDto;
import com.kuet.kuet_connect.dto.DepartmentAnalyticsResponseDto;

public interface AdminDashboardService {

    AdminDashboardStatsDto getDashboardStats();

    DepartmentAnalyticsResponseDto getDepartmentAlumniAnalytics();
}

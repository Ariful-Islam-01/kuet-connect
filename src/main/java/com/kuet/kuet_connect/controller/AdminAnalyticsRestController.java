package com.kuet.kuet_connect.controller;

import com.kuet.kuet_connect.dto.DepartmentAnalyticsResponseDto;
import com.kuet.kuet_connect.service.AdminDashboardService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin/analytics")
@PreAuthorize("hasRole('ADMIN')")
public class AdminAnalyticsRestController {

    private final AdminDashboardService adminDashboardService;

    public AdminAnalyticsRestController(AdminDashboardService adminDashboardService) {
        this.adminDashboardService = adminDashboardService;
    }

    @GetMapping("/departments")
    public ResponseEntity<DepartmentAnalyticsResponseDto> getDepartmentAnalytics() {
        return ResponseEntity.ok(adminDashboardService.getDepartmentAlumniAnalytics());
    }
}

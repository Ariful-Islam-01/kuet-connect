package com.kuet.kuet_connect.controller;

import com.kuet.kuet_connect.dto.AdminDashboardStatsDto;
import com.kuet.kuet_connect.entity.AlumniVerificationRequest;
import com.kuet.kuet_connect.security.CustomUserDetails;
import com.kuet.kuet_connect.service.AdminDashboardService;
import com.kuet.kuet_connect.service.AlumniVerificationService;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

@Controller
@RequestMapping("/admin")
@PreAuthorize("hasRole('ADMIN')")
public class AdminController {

    private final AdminDashboardService adminDashboardService;
    private final AlumniVerificationService verificationService;

    public AdminController(AdminDashboardService adminDashboardService,
                           AlumniVerificationService verificationService) {
        this.adminDashboardService = adminDashboardService;
        this.verificationService = verificationService;
    }

    @GetMapping("/dashboard")
    public String dashboard(Model model) {
        AdminDashboardStatsDto stats = adminDashboardService.getDashboardStats();

        model.addAttribute("stats", stats);
        model.addAttribute("totalUsers", stats.totalUsers());
        model.addAttribute("pendingVerifications", stats.pendingVerifications());
        return "admin/dashboard";
    }

    @GetMapping("/verifications")
    public String verificationList(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            Model model) {

        Pageable pageable = PageRequest.of(page, size);
        Page<AlumniVerificationRequest> requestPage = verificationService.getPendingRequests(pageable);

        model.addAttribute("requestPage", requestPage);
        model.addAttribute("requests", requestPage.getContent());
        model.addAttribute("currentPage", page);
        model.addAttribute("totalPages", requestPage.getTotalPages());
        return "admin/verifications";
    }

    @PostMapping("/verifications/{id}/approve")
    public String approveVerification(@PathVariable Long id, @AuthenticationPrincipal CustomUserDetails adminDetails) {
        Long adminId = adminDetails != null ? adminDetails.getId() : 1L;
        verificationService.approveRequest(id, adminId);
        return "redirect:/admin/verifications?approved=true";
    }

    @PostMapping("/verifications/{id}/reject")
    public String rejectVerification(@PathVariable Long id,
                                     @RequestParam(required = false) String reason,
                                     @AuthenticationPrincipal CustomUserDetails adminDetails) {
        Long adminId = adminDetails != null ? adminDetails.getId() : 1L;
        verificationService.rejectRequest(id, reason, adminId);
        return "redirect:/admin/verifications?rejected=true";
    }
}

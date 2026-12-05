package com.kuet.kuet_connect.controller;

import com.kuet.kuet_connect.entity.User;
import com.kuet.kuet_connect.entity.enums.RoleType;
import com.kuet.kuet_connect.entity.enums.UserStatus;
import com.kuet.kuet_connect.exception.BadRequestException;
import com.kuet.kuet_connect.security.CustomUserDetails;
import com.kuet.kuet_connect.security.SecurityUtils;
import com.kuet.kuet_connect.service.AdminUserService;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/admin/users")
@PreAuthorize("hasRole('ADMIN')")
public class AdminUserController {

    private final AdminUserService adminUserService;
    private final SecurityUtils securityUtils;

    public AdminUserController(AdminUserService adminUserService, SecurityUtils securityUtils) {
        this.adminUserService = adminUserService;
        this.securityUtils = securityUtils;
    }

    @GetMapping
    public String listUsers(
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) RoleType role,
            @RequestParam(required = false) UserStatus status,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "12") int size,
            @AuthenticationPrincipal CustomUserDetails adminDetails,
            Model model) {

        Pageable pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "createdAt"));
        Page<User> userPage = adminUserService.searchUsers(keyword, role, status, pageable);

        model.addAttribute("userPage", userPage);
        model.addAttribute("users", userPage.getContent());
        model.addAttribute("keyword", keyword);
        model.addAttribute("selectedRole", role);
        model.addAttribute("selectedStatus", status);
        model.addAttribute("roles", RoleType.values());
        model.addAttribute("statuses", UserStatus.values());
        model.addAttribute("currentPage", page);
        model.addAttribute("totalPages", userPage.getTotalPages());
        model.addAttribute("totalUsers", adminUserService.countTotalUsers());
        model.addAttribute("activeUsers", adminUserService.countUsersByStatus(UserStatus.ACTIVE));
        model.addAttribute("suspendedUsers", adminUserService.countUsersByStatus(UserStatus.SUSPENDED));
        model.addAttribute("currentAdminId", resolveAdminId(adminDetails));
        return "admin/users";
    }

    @GetMapping("/{id}")
    public String viewUserDetails(@PathVariable Long id,
                                  @AuthenticationPrincipal CustomUserDetails adminDetails,
                                  Model model) {
        User targetUser = adminUserService.getUserById(id);
        model.addAttribute("targetUser", targetUser);
        model.addAttribute("currentAdminId", resolveAdminId(adminDetails));
        return "admin/user-detail";
    }

    @PostMapping("/{id}/toggle-enabled")
    public String toggleEnabled(@PathVariable Long id,
                                @AuthenticationPrincipal CustomUserDetails adminDetails,
                                RedirectAttributes redirectAttributes) {
        try {
            User updated = adminUserService.toggleEnabled(id, resolveAdminId(adminDetails));
            String state = updated.isEnabled() ? "enabled" : "disabled";
            redirectAttributes.addFlashAttribute("successMessage",
                    "Account for " + updated.getFullName() + " has been " + state + ".");
        } catch (BadRequestException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
        }
        return "redirect:/admin/users";
    }

    @PostMapping("/{id}/status")
    public String updateStatus(@PathVariable Long id,
                               @RequestParam UserStatus status,
                               @AuthenticationPrincipal CustomUserDetails adminDetails,
                               RedirectAttributes redirectAttributes) {
        try {
            User updated = adminUserService.updateUserStatus(id, status, resolveAdminId(adminDetails));
            redirectAttributes.addFlashAttribute("successMessage",
                    "Status for " + updated.getFullName() + " updated to " + updated.getStatus() + ".");
        } catch (BadRequestException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
        }
        return "redirect:/admin/users";
    }

    @PostMapping("/{id}/toggle-admin")
    public String toggleAdminRole(@PathVariable Long id,
                                  @AuthenticationPrincipal CustomUserDetails adminDetails,
                                  RedirectAttributes redirectAttributes) {
        try {
            User updated = adminUserService.toggleAdminRole(id, resolveAdminId(adminDetails));
            boolean isAdmin = updated.getRoles().stream().anyMatch(r -> r.getName() == RoleType.ROLE_ADMIN);
            redirectAttributes.addFlashAttribute("successMessage",
                    (isAdmin ? "Granted ROLE_ADMIN to " : "Removed ROLE_ADMIN from ") + updated.getFullName() + ".");
        } catch (BadRequestException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
        }
        return "redirect:/admin/users";
    }

    private Long resolveAdminId(CustomUserDetails adminDetails) {
        if (adminDetails != null) {
            return adminDetails.getId();
        }
        return securityUtils.getCurrentUserId().orElse(-1L);
    }
}

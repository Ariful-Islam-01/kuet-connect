package com.kuet.kuet_connect.controller;

import com.kuet.kuet_connect.dto.ChangePasswordDto;
import com.kuet.kuet_connect.dto.UserProfileDto;
import com.kuet.kuet_connect.dto.UserProfileUpdateDto;
import com.kuet.kuet_connect.security.CustomUserDetails;
import com.kuet.kuet_connect.service.UserService;
import jakarta.validation.Valid;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;

@Controller
@RequestMapping("/profile")
public class UserController {

    private final UserService userService;

    public UserController(UserService userService) {
        this.userService = userService;
    }

    @GetMapping
    public String viewProfile(@AuthenticationPrincipal CustomUserDetails userDetails, Model model) {
        if (userDetails == null) {
            return "redirect:/login";
        }
        UserProfileDto profile = userService.getUserProfile(userDetails.getId());
        model.addAttribute("profile", profile);
        return "profile/view";
    }

    @GetMapping("/edit")
    public String editProfileForm(@AuthenticationPrincipal CustomUserDetails userDetails, Model model) {
        if (userDetails == null) {
            return "redirect:/login";
        }
        UserProfileDto profile = userService.getUserProfile(userDetails.getId());

        UserProfileUpdateDto dto = new UserProfileUpdateDto();
        dto.setFullName(profile.getFullName());
        dto.setPhoneNumber(profile.getPhoneNumber());
        dto.setLocation(profile.getLocation());
        dto.setBio(profile.getBio());
        dto.setCurrentDesignation(profile.getCurrentDesignation());
        dto.setCurrentCompany(profile.getCurrentCompany());
        dto.setIndustry(profile.getIndustry());
        dto.setLinkedinUrl(profile.getLinkedinUrl());
        dto.setGithubUrl(profile.getGithubUrl());

        model.addAttribute("profileUpdate", dto);
        model.addAttribute("profile", profile);
        return "profile/edit";
    }

    @PostMapping("/edit")
    public String updateProfile(
            @AuthenticationPrincipal CustomUserDetails userDetails,
            @Valid @ModelAttribute("profileUpdate") UserProfileUpdateDto dto,
            BindingResult bindingResult,
            Model model) {

        if (userDetails == null) {
            return "redirect:/login";
        }

        if (bindingResult.hasErrors()) {
            UserProfileDto profile = userService.getUserProfile(userDetails.getId());
            model.addAttribute("profile", profile);
            return "profile/edit";
        }

        // Securely updating ONLY the authenticated user (no target userId accepted)
        userService.updateUserProfile(userDetails.getId(), dto);
        return "redirect:/profile?updated=true";
    }

    @GetMapping("/change-password")
    public String changePasswordForm(Model model) {
        if (!model.containsAttribute("passwordDto")) {
            model.addAttribute("passwordDto", new ChangePasswordDto());
        }
        return "profile/change-password";
    }

    @PostMapping("/change-password")
    public String changePassword(
            @AuthenticationPrincipal CustomUserDetails userDetails,
            @Valid @ModelAttribute("passwordDto") ChangePasswordDto dto,
            BindingResult bindingResult,
            Model model) {

        if (userDetails == null) {
            return "redirect:/login";
        }

        if (bindingResult.hasErrors()) {
            return "profile/change-password";
        }

        try {
            userService.changePassword(userDetails.getId(), dto);
            return "redirect:/profile?passwordChanged=true";
        } catch (IllegalArgumentException ex) {
            model.addAttribute("errorMessage", ex.getMessage());
            return "profile/change-password";
        }
    }
}

package com.kuet.kuet_connect.controller;

import com.kuet.kuet_connect.security.CustomUserDetails;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;

@Controller
@RequestMapping("/alumni/exclusive")
public class AlumniExclusiveController {

    @GetMapping
    @PreAuthorize("hasRole('ALUMNI') and @securityUtils.isCurrentAlumniVerified()")
    public String exclusivePortal(@AuthenticationPrincipal CustomUserDetails userDetails, Model model) {
        model.addAttribute("user", userDetails.getUser());
        return "alumni/exclusive";
    }
}

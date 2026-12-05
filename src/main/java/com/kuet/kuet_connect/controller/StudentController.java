package com.kuet.kuet_connect.controller;

import com.kuet.kuet_connect.security.CustomUserDetails;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;

@Controller
@RequestMapping("/student")
public class StudentController {

    @GetMapping("/dashboard")
    public String dashboard(@AuthenticationPrincipal Object principal, Model model) {
        if (principal instanceof CustomUserDetails userDetails) {
            model.addAttribute("student", userDetails.getUser());
        }
        return "student/dashboard";
    }
}

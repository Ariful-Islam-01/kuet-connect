package com.kuet.kuet_connect.controller;

import com.kuet.kuet_connect.entity.AlumniVerificationRequest;
import com.kuet.kuet_connect.entity.User;
import com.kuet.kuet_connect.entity.enums.VerificationStatus;
import com.kuet.kuet_connect.repository.AlumniVerificationRequestRepository;
import com.kuet.kuet_connect.repository.UserRepository;
import com.kuet.kuet_connect.security.CustomUserDetails;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.time.LocalDateTime;
import java.util.List;

@Controller
@RequestMapping("/admin")
public class AdminController {

    private final UserRepository userRepository;
    private final AlumniVerificationRequestRepository verificationRequestRepository;

    public AdminController(UserRepository userRepository,
                           AlumniVerificationRequestRepository verificationRequestRepository) {
        this.userRepository = userRepository;
        this.verificationRequestRepository = verificationRequestRepository;
    }

    @GetMapping("/dashboard")
    public String dashboard(Model model) {
        long totalUsers = userRepository.count();
        long pendingVerifications = verificationRequestRepository.findByStatusOrderBySubmittedAtDesc(VerificationStatus.PENDING).size();

        model.addAttribute("totalUsers", totalUsers);
        model.addAttribute("pendingVerifications", pendingVerifications);
        return "admin/dashboard";
    }

    @GetMapping("/verifications")
    public String verificationList(Model model) {
        List<AlumniVerificationRequest> pending = verificationRequestRepository.findByStatusOrderBySubmittedAtDesc(VerificationStatus.PENDING);
        model.addAttribute("requests", pending);
        return "admin/verifications";
    }

    @PostMapping("/verifications/{id}/approve")
    public String approveVerification(@PathVariable Long id, @AuthenticationPrincipal CustomUserDetails adminDetails) {
        verificationRequestRepository.findById(id).ifPresent(req -> {
            req.setStatus(VerificationStatus.APPROVED);
            req.setReviewedAt(LocalDateTime.now());
            if (adminDetails != null) {
                req.setReviewedBy(adminDetails.getUser());
            }
            if (req.getUser().getAlumniProfile() != null) {
                req.getUser().getAlumniProfile().setVerified(true);
            }
            verificationRequestRepository.save(req);
        });
        return "redirect:/admin/verifications?approved=true";
    }

    @PostMapping("/verifications/{id}/reject")
    public String rejectVerification(@PathVariable Long id,
                                     @RequestParam(required = false, defaultValue = "Documents do not match institutional records.") String reason,
                                     @AuthenticationPrincipal CustomUserDetails adminDetails) {
        verificationRequestRepository.findById(id).ifPresent(req -> {
            req.setStatus(VerificationStatus.REJECTED);
            req.setRejectionReason(reason);
            req.setReviewedAt(LocalDateTime.now());
            if (adminDetails != null) {
                req.setReviewedBy(adminDetails.getUser());
            }
            if (req.getUser().getAlumniProfile() != null) {
                req.getUser().getAlumniProfile().setVerified(false);
            }
            verificationRequestRepository.save(req);
        });
        return "redirect:/admin/verifications?rejected=true";
    }
}

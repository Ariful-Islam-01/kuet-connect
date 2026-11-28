package com.kuet.kuet_connect.controller;

import com.kuet.kuet_connect.dto.AlumniPublicResponseDto;
import com.kuet.kuet_connect.entity.AlumniProfile;
import com.kuet.kuet_connect.entity.AlumniVerificationRequest;
import com.kuet.kuet_connect.security.SecurityUtils;
import com.kuet.kuet_connect.service.AlumniProfileService;
import com.kuet.kuet_connect.service.AlumniVerificationService;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;
import java.util.Optional;

@RestController
@RequestMapping("/api/alumni")
public class AlumniRestController {

    private final AlumniProfileService alumniProfileService;
    private final AlumniVerificationService alumniVerificationService;
    private final SecurityUtils securityUtils;

    public AlumniRestController(AlumniProfileService alumniProfileService,
                                AlumniVerificationService alumniVerificationService,
                                SecurityUtils securityUtils) {
        this.alumniProfileService = alumniProfileService;
        this.alumniVerificationService = alumniVerificationService;
        this.securityUtils = securityUtils;
    }

    @GetMapping
    public ResponseEntity<Page<AlumniPublicResponseDto>> searchAlumni(
            @RequestParam(required = false) String name,
            @RequestParam(required = false) String department,
            @RequestParam(required = false) Integer passingYear,
            @RequestParam(required = false) String company,
            @RequestParam(required = false, defaultValue = "true") Boolean verifiedOnly,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            Authentication authentication) {

        boolean isMemberOrAdmin = authentication != null && authentication.isAuthenticated() &&
                !(authentication.getPrincipal() instanceof String && authentication.getPrincipal().equals("anonymousUser"));

        Pageable pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "passingYear").and(Sort.by(Sort.Direction.ASC, "id")));
        Page<AlumniProfile> result = alumniProfileService.searchAlumni(name, department, passingYear, company, verifiedOnly, pageable);

        Page<AlumniPublicResponseDto> dtoPage = result.map(p -> AlumniPublicResponseDto.fromEntity(p, isMemberOrAdmin));
        return ResponseEntity.ok(dtoPage);
    }

    @GetMapping("/{id}")
    public ResponseEntity<AlumniPublicResponseDto> getAlumniProfile(
            @PathVariable Long id,
            Authentication authentication) {

        boolean isMemberOrAdmin = authentication != null && authentication.isAuthenticated() &&
                !(authentication.getPrincipal() instanceof String && authentication.getPrincipal().equals("anonymousUser"));

        AlumniProfile profile = alumniProfileService.getProfileById(id);
        return ResponseEntity.ok(AlumniPublicResponseDto.fromEntity(profile, isMemberOrAdmin));
    }

    @GetMapping("/departments")
    public ResponseEntity<List<String>> getDepartments() {
        return ResponseEntity.ok(alumniProfileService.getAvailableDepartments());
    }

    @GetMapping("/verification-status")
    public ResponseEntity<?> getVerificationStatus() {
        Optional<Long> currentUserId = securityUtils.getCurrentUserId();
        if (currentUserId.isEmpty()) {
            return ResponseEntity.status(401).body(Map.of("error", "Unauthorized", "message", "User is not logged in"));
        }

        Optional<AlumniVerificationRequest> latest = alumniVerificationService.getLatestRequest(currentUserId.get());
        if (latest.isEmpty()) {
            return ResponseEntity.ok(Map.of("status", "NOT_SUBMITTED", "verified", securityUtils.isCurrentAlumniVerified()));
        }

        AlumniVerificationRequest req = latest.get();
        return ResponseEntity.ok(Map.of(
                "status", req.getStatus().name(),
                "verified", securityUtils.isCurrentAlumniVerified(),
                "studentId", req.getStudentId(),
                "submittedAt", req.getSubmittedAt(),
                "rejectionReason", req.getRejectionReason() != null ? req.getRejectionReason() : ""
        ));
    }
}

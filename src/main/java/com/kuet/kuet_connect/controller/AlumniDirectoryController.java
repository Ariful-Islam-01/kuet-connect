package com.kuet.kuet_connect.controller;

import com.kuet.kuet_connect.entity.AlumniProfile;
import com.kuet.kuet_connect.service.AlumniProfileService;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;

@Controller
public class AlumniDirectoryController {

    private final AlumniProfileService alumniProfileService;

    public AlumniDirectoryController(AlumniProfileService alumniProfileService) {
        this.alumniProfileService = alumniProfileService;
    }

    @GetMapping("/alumni/directory")
    public String directory(
            @RequestParam(required = false) String name,
            @RequestParam(required = false) String department,
            @RequestParam(required = false) Integer passingYear,
            @RequestParam(required = false) String company,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "9") int size,
            Model model) {

        Pageable pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "passingYear").and(Sort.by(Sort.Direction.ASC, "id")));
        // By specification, display all approved (verified) alumni
        Page<AlumniProfile> alumniPage = alumniProfileService.searchAlumni(name, department, passingYear, company, true, pageable);

        model.addAttribute("alumniPage", alumniPage);
        model.addAttribute("alumniList", alumniPage.getContent());
        model.addAttribute("departments", alumniProfileService.getAvailableDepartments());
        model.addAttribute("name", name);
        model.addAttribute("selectedDepartment", department);
        model.addAttribute("selectedPassingYear", passingYear);
        model.addAttribute("selectedCompany", company);
        model.addAttribute("currentPage", page);
        model.addAttribute("totalPages", alumniPage.getTotalPages());
        model.addAttribute("totalElements", alumniPage.getTotalElements());

        return "alumni/directory";
    }

    @GetMapping("/alumni/profile/view/{id}")
    public String viewProfile(@PathVariable Long id, Model model) {
        AlumniProfile profile = alumniProfileService.getProfileById(id);
        model.addAttribute("profile", profile);
        return "alumni/profile-view";
    }
}

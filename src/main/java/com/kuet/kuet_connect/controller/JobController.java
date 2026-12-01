package com.kuet.kuet_connect.controller;

import com.kuet.kuet_connect.dto.JobRequestDto;
import com.kuet.kuet_connect.dto.JobResponseDto;
import com.kuet.kuet_connect.dto.JobSearchFilterDto;
import com.kuet.kuet_connect.entity.enums.EmploymentType;
import com.kuet.kuet_connect.entity.enums.JobStatus;
import com.kuet.kuet_connect.exception.BadRequestException;
import com.kuet.kuet_connect.security.SecurityUtils;
import com.kuet.kuet_connect.service.JobApplicationService;
import com.kuet.kuet_connect.service.JobService;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/jobs")
public class JobController {

    private final JobService jobService;
    private final JobApplicationService jobApplicationService;
    private final SecurityUtils securityUtils;

    public JobController(JobService jobService,
                         JobApplicationService jobApplicationService,
                         SecurityUtils securityUtils) {
        this.jobService = jobService;
        this.jobApplicationService = jobApplicationService;
        this.securityUtils = securityUtils;
    }

    @GetMapping
    public String listJobs(
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String location,
            @RequestParam(required = false) EmploymentType employmentType,
            @RequestParam(required = false) String company,
            @RequestParam(required = false) JobStatus status,
            @RequestParam(required = false, defaultValue = "true") Boolean activeOnly,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "9") int size,
            Model model) {

        JobSearchFilterDto filter = new JobSearchFilterDto();
        filter.setKeyword(keyword);
        filter.setLocation(location);
        filter.setEmploymentType(employmentType);
        filter.setCompany(company);
        filter.setStatus(status);
        filter.setActiveOnly(status == JobStatus.CLOSED ? Boolean.FALSE : activeOnly);

        Pageable pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "createdAt"));
        Page<JobResponseDto> jobPage = jobService.searchJobs(filter, pageable);

        model.addAttribute("jobPage", jobPage);
        model.addAttribute("jobs", jobPage.getContent());
        model.addAttribute("filter", filter);
        model.addAttribute("employmentTypes", EmploymentType.values());
        model.addAttribute("statuses", JobStatus.values());
        model.addAttribute("currentPage", page);
        model.addAttribute("totalPages", jobPage.getTotalPages());
        model.addAttribute("totalElements", jobPage.getTotalElements());
        model.addAttribute("canPostJob", securityUtils.hasRole("ALUMNI") && securityUtils.isCurrentAlumniVerified());
        return "jobs/list";
    }

    @GetMapping("/{id}")
    public String viewJob(@PathVariable Long id, Model model) {
        JobResponseDto job = jobService.getJobById(id);
        Long currentUserId = securityUtils.getCurrentUserId().orElse(null);
        boolean canManage = securityUtils.hasRole("ADMIN") ||
                (currentUserId != null && currentUserId.equals(job.getPostedById()));

        model.addAttribute("job", job);
        model.addAttribute("canManage", canManage);
        model.addAttribute("hasApplied", jobApplicationService.hasStudentApplied(id));
        return "jobs/detail";
    }

    @GetMapping("/new")
    @PreAuthorize("hasRole('ALUMNI') and @securityUtils.isCurrentAlumniVerified()")
    public String showCreateForm(Model model) {
        model.addAttribute("jobDto", new JobRequestDto());
        model.addAttribute("employmentTypes", EmploymentType.values());
        model.addAttribute("isEdit", false);
        return "jobs/form";
    }

    @PostMapping
    @PreAuthorize("hasRole('ALUMNI') and @securityUtils.isCurrentAlumniVerified()")
    public String createJob(@Valid @ModelAttribute("jobDto") JobRequestDto jobDto,
                            BindingResult result,
                            Model model,
                            RedirectAttributes redirectAttributes) {
        if (result.hasErrors()) {
            model.addAttribute("employmentTypes", EmploymentType.values());
            model.addAttribute("isEdit", false);
            return "jobs/form";
        }
        try {
            JobResponseDto created = jobService.createJob(jobDto);
            redirectAttributes.addFlashAttribute("successMessage", "Job posted successfully!");
            return "redirect:/jobs/" + created.getId();
        } catch (BadRequestException ex) {
            model.addAttribute("errorMessage", ex.getMessage());
            model.addAttribute("employmentTypes", EmploymentType.values());
            model.addAttribute("isEdit", false);
            return "jobs/form";
        }
    }

    @GetMapping("/{id}/edit")
    @PreAuthorize("hasAnyRole('ALUMNI', 'ADMIN')")
    public String showEditForm(@PathVariable Long id, Model model) {
        JobRequestDto jobDto = jobService.getJobForEdit(id);
        model.addAttribute("jobDto", jobDto);
        model.addAttribute("jobId", id);
        model.addAttribute("employmentTypes", EmploymentType.values());
        model.addAttribute("isEdit", true);
        return "jobs/form";
    }

    @PostMapping("/{id}/edit")
    @PreAuthorize("hasAnyRole('ALUMNI', 'ADMIN')")
    public String updateJob(@PathVariable Long id,
                            @Valid @ModelAttribute("jobDto") JobRequestDto jobDto,
                            BindingResult result,
                            Model model,
                            RedirectAttributes redirectAttributes) {
        if (result.hasErrors()) {
            model.addAttribute("jobId", id);
            model.addAttribute("employmentTypes", EmploymentType.values());
            model.addAttribute("isEdit", true);
            return "jobs/form";
        }
        try {
            jobService.updateJob(id, jobDto);
            redirectAttributes.addFlashAttribute("successMessage", "Job updated successfully!");
            return "redirect:/jobs/" + id;
        } catch (BadRequestException ex) {
            model.addAttribute("jobId", id);
            model.addAttribute("errorMessage", ex.getMessage());
            model.addAttribute("employmentTypes", EmploymentType.values());
            model.addAttribute("isEdit", true);
            return "jobs/form";
        }
    }

    @PostMapping("/{id}/close")
    @PreAuthorize("hasAnyRole('ALUMNI', 'ADMIN')")
    public String closeJob(@PathVariable Long id, RedirectAttributes redirectAttributes) {
        jobService.closeJob(id);
        redirectAttributes.addFlashAttribute("successMessage", "Job posting has been closed.");
        return "redirect:/jobs/" + id;
    }

    @PostMapping("/{id}/delete")
    @PreAuthorize("hasAnyRole('ALUMNI', 'ADMIN')")
    public String deleteJob(@PathVariable Long id, RedirectAttributes redirectAttributes) {
        try {
            jobService.deleteJob(id);
            redirectAttributes.addFlashAttribute("successMessage", "Job posting deleted successfully.");
            return "redirect:/jobs";
        } catch (BadRequestException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
            return "redirect:/jobs/" + id;
        }
    }

    @GetMapping("/my-posts")
    @PreAuthorize("hasRole('ALUMNI')")
    public String myPostedJobs(@RequestParam(defaultValue = "0") int page,
                               @RequestParam(defaultValue = "10") int size,
                               Model model) {
        Pageable pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "createdAt"));
        Page<JobResponseDto> jobPage = jobService.getMyPostedJobs(pageable);

        model.addAttribute("jobPage", jobPage);
        model.addAttribute("jobs", jobPage.getContent());
        model.addAttribute("currentPage", page);
        model.addAttribute("totalPages", jobPage.getTotalPages());
        return "jobs/my-posts";
    }
}

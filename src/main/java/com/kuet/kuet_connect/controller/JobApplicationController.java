package com.kuet.kuet_connect.controller;

import com.kuet.kuet_connect.dto.JobApplicationRequestDto;
import com.kuet.kuet_connect.dto.JobApplicationResponseDto;
import com.kuet.kuet_connect.dto.JobResponseDto;
import com.kuet.kuet_connect.entity.enums.ApplicationStatus;
import com.kuet.kuet_connect.exception.BadRequestException;
import com.kuet.kuet_connect.exception.DuplicateApplicationException;
import com.kuet.kuet_connect.service.JobApplicationService;
import com.kuet.kuet_connect.service.JobService;
import jakarta.validation.Valid;
import org.springframework.core.io.Resource;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
public class JobApplicationController {

    private final JobApplicationService jobApplicationService;
    private final JobService jobService;

    public JobApplicationController(JobApplicationService jobApplicationService, JobService jobService) {
        this.jobApplicationService = jobApplicationService;
        this.jobService = jobService;
    }

    @GetMapping("/jobs/{jobId}/apply")
    @PreAuthorize("hasRole('STUDENT')")
    public String showApplyForm(@PathVariable Long jobId, Model model, RedirectAttributes redirectAttributes) {
        JobResponseDto job = jobService.getJobById(jobId);
        if (jobApplicationService.hasStudentApplied(jobId)) {
            redirectAttributes.addFlashAttribute("errorMessage", "You have already applied for this job.");
            return "redirect:/jobs/" + jobId;
        }
        model.addAttribute("job", job);
        model.addAttribute("applicationDto", new JobApplicationRequestDto());
        return "jobs/apply";
    }

    @PostMapping("/jobs/{jobId}/apply")
    @PreAuthorize("hasRole('STUDENT')")
    public String submitApplication(@PathVariable Long jobId,
                                    @Valid @ModelAttribute("applicationDto") JobApplicationRequestDto applicationDto,
                                    BindingResult result,
                                    @RequestParam("resume") MultipartFile resume,
                                    Model model,
                                    RedirectAttributes redirectAttributes) {
        if (result.hasErrors()) {
            model.addAttribute("job", jobService.getJobById(jobId));
            return "jobs/apply";
        }
        try {
            jobApplicationService.submitApplication(jobId, applicationDto.getCoverLetter(), resume);
            redirectAttributes.addFlashAttribute("successMessage", "Your application has been submitted successfully!");
            return "redirect:/applications/my";
        } catch (DuplicateApplicationException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
            return "redirect:/jobs/" + jobId;
        } catch (BadRequestException ex) {
            model.addAttribute("job", jobService.getJobById(jobId));
            model.addAttribute("errorMessage", ex.getMessage());
            return "jobs/apply";
        }
    }

    @GetMapping("/jobs/{jobId}/applications")
    @PreAuthorize("hasAnyRole('ALUMNI', 'ADMIN')")
    public String viewJobApplications(@PathVariable Long jobId,
                                      @RequestParam(defaultValue = "0") int page,
                                      @RequestParam(defaultValue = "10") int size,
                                      Model model) {
        JobResponseDto job = jobService.getJobById(jobId);
        Pageable pageable = PageRequest.of(page, size);
        Page<JobApplicationResponseDto> applicationPage = jobApplicationService.getApplicationsForJob(jobId, pageable);

        model.addAttribute("job", job);
        model.addAttribute("applicationPage", applicationPage);
        model.addAttribute("applications", applicationPage.getContent());
        model.addAttribute("statuses", ApplicationStatus.values());
        model.addAttribute("currentPage", page);
        model.addAttribute("totalPages", applicationPage.getTotalPages());
        return "jobs/applications";
    }

    @PostMapping("/applications/{applicationId}/status")
    @PreAuthorize("hasAnyRole('ALUMNI', 'ADMIN')")
    public String updateStatus(@PathVariable Long applicationId,
                               @RequestParam("jobId") Long jobId,
                               @RequestParam("status") ApplicationStatus status,
                               RedirectAttributes redirectAttributes) {
        try {
            jobApplicationService.updateApplicationStatus(applicationId, status);
            redirectAttributes.addFlashAttribute("successMessage", "Application status updated to " + status + ".");
        } catch (BadRequestException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
        }
        return "redirect:/jobs/" + jobId + "/applications";
    }

    @GetMapping("/applications/my")
    @PreAuthorize("hasRole('STUDENT')")
    public String myApplications(@RequestParam(defaultValue = "0") int page,
                                 @RequestParam(defaultValue = "10") int size,
                                 Model model) {
        Pageable pageable = PageRequest.of(page, size);
        Page<JobApplicationResponseDto> applicationPage = jobApplicationService.getMyApplications(pageable);

        model.addAttribute("applicationPage", applicationPage);
        model.addAttribute("applications", applicationPage.getContent());
        model.addAttribute("currentPage", page);
        model.addAttribute("totalPages", applicationPage.getTotalPages());
        return "jobs/my-applications";
    }

    @GetMapping("/applications/{applicationId}/resume")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<Resource> downloadResume(@PathVariable Long applicationId) {
        JobApplicationService.ResumeDownload download = jobApplicationService.downloadResume(applicationId);
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_PDF);
        headers.setContentDisposition(ContentDisposition.attachment()
                .filename(download.originalFileName())
                .build());
        return ResponseEntity.ok()
                .headers(headers)
                .body(download.resource());
    }
}


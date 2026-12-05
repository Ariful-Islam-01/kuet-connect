package com.kuet.kuet_connect.controller;

import com.kuet.kuet_connect.dto.JobRequestDto;
import com.kuet.kuet_connect.dto.JobResponseDto;
import com.kuet.kuet_connect.dto.JobSearchFilterDto;
import com.kuet.kuet_connect.entity.enums.EmploymentType;
import com.kuet.kuet_connect.entity.enums.JobStatus;
import com.kuet.kuet_connect.service.JobService;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/jobs")
public class JobRestController {

    private final JobService jobService;

    public JobRestController(JobService jobService) {
        this.jobService = jobService;
    }

    @GetMapping
    public ResponseEntity<Page<JobResponseDto>> listJobs(
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String location,
            @RequestParam(required = false) EmploymentType employmentType,
            @RequestParam(required = false) String company,
            @RequestParam(required = false) JobStatus status,
            @RequestParam(required = false, defaultValue = "true") Boolean activeOnly,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {

        JobSearchFilterDto filter = new JobSearchFilterDto();
        filter.setKeyword(keyword);
        filter.setLocation(location);
        filter.setEmploymentType(employmentType);
        filter.setCompany(company);
        filter.setStatus(status);
        filter.setActiveOnly(status == JobStatus.CLOSED ? Boolean.FALSE : activeOnly);

        Pageable pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "createdAt"));
        return ResponseEntity.ok(jobService.searchJobs(filter, pageable));
    }

    @GetMapping("/{id}")
    public ResponseEntity<JobResponseDto> getJob(@PathVariable Long id) {
        return ResponseEntity.ok(jobService.getJobById(id));
    }

    @PostMapping
    @PreAuthorize("hasRole('ALUMNI') and @securityUtils.isCurrentAlumniVerified()")
    public ResponseEntity<JobResponseDto> createJob(@Valid @RequestBody JobRequestDto dto) {
        JobResponseDto created = jobService.createJob(dto);
        return ResponseEntity.status(HttpStatus.CREATED).body(created);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('ALUMNI', 'ADMIN')")
    public ResponseEntity<JobResponseDto> updateJob(@PathVariable Long id,
                                                    @Valid @RequestBody JobRequestDto dto) {
        return ResponseEntity.ok(jobService.updateJob(id, dto));
    }

    @PatchMapping("/{id}/close")
    @PreAuthorize("hasAnyRole('ALUMNI', 'ADMIN')")
    public ResponseEntity<JobResponseDto> closeJob(@PathVariable Long id) {
        return ResponseEntity.ok(jobService.closeJob(id));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAnyRole('ALUMNI', 'ADMIN')")
    public ResponseEntity<Void> deleteJob(@PathVariable Long id) {
        jobService.deleteJob(id);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/my-posts")
    @PreAuthorize("hasRole('ALUMNI')")
    public ResponseEntity<Page<JobResponseDto>> getMyPostedJobs(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {
        Pageable pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "createdAt"));
        return ResponseEntity.ok(jobService.getMyPostedJobs(pageable));
    }
}


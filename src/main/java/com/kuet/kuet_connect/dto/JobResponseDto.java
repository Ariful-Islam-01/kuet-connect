package com.kuet.kuet_connect.dto;

import com.kuet.kuet_connect.entity.Job;
import com.kuet.kuet_connect.entity.User;
import com.kuet.kuet_connect.entity.enums.EmploymentType;
import com.kuet.kuet_connect.entity.enums.JobStatus;

import java.time.LocalDate;
import java.time.LocalDateTime;

public class JobResponseDto {

    private Long id;
    private String title;
    private String description;
    private String companyName;
    private String location;
    private EmploymentType employmentType;
    private String employmentTypeDisplay;
    private String salaryInfo;
    private LocalDate applicationDeadline;
    private JobStatus status;
    private boolean expired;
    private Long postedById;
    private String postedByName;
    private String postedByDepartment;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    public JobResponseDto() {
    }

    public static JobResponseDto fromEntity(Job job) {
        JobResponseDto dto = new JobResponseDto();
        dto.setId(job.getId());
        dto.setTitle(job.getTitle());
        dto.setDescription(job.getDescription());
        dto.setCompanyName(job.getCompanyName());
        dto.setLocation(job.getLocation());
        dto.setEmploymentType(job.getEmploymentType());
        dto.setEmploymentTypeDisplay(job.getEmploymentType() != null ? job.getEmploymentType().getDisplayName() : null);
        dto.setSalaryInfo(job.getSalaryInfo());
        dto.setApplicationDeadline(job.getApplicationDeadline());
        dto.setStatus(job.getStatus());
        dto.setExpired(job.getApplicationDeadline() != null && job.getApplicationDeadline().isBefore(LocalDate.now()));

        User owner = job.getPostedBy();
        if (owner != null) {
            dto.setPostedById(owner.getId());
            dto.setPostedByName(owner.getFullName());
            dto.setPostedByDepartment(owner.getDepartment());
        }

        dto.setCreatedAt(job.getCreatedAt());
        dto.setUpdatedAt(job.getUpdatedAt());
        return dto;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public String getCompanyName() {
        return companyName;
    }

    public void setCompanyName(String companyName) {
        this.companyName = companyName;
    }

    public String getLocation() {
        return location;
    }

    public void setLocation(String location) {
        this.location = location;
    }

    public EmploymentType getEmploymentType() {
        return employmentType;
    }

    public void setEmploymentType(EmploymentType employmentType) {
        this.employmentType = employmentType;
    }

    public String getEmploymentTypeDisplay() {
        return employmentTypeDisplay;
    }

    public void setEmploymentTypeDisplay(String employmentTypeDisplay) {
        this.employmentTypeDisplay = employmentTypeDisplay;
    }

    public String getSalaryInfo() {
        return salaryInfo;
    }

    public void setSalaryInfo(String salaryInfo) {
        this.salaryInfo = salaryInfo;
    }

    public LocalDate getApplicationDeadline() {
        return applicationDeadline;
    }

    public void setApplicationDeadline(LocalDate applicationDeadline) {
        this.applicationDeadline = applicationDeadline;
    }

    public JobStatus getStatus() {
        return status;
    }

    public void setStatus(JobStatus status) {
        this.status = status;
    }

    public boolean isExpired() {
        return expired;
    }

    public void setExpired(boolean expired) {
        this.expired = expired;
    }

    public Long getPostedById() {
        return postedById;
    }

    public void setPostedById(Long postedById) {
        this.postedById = postedById;
    }

    public String getPostedByName() {
        return postedByName;
    }

    public void setPostedByName(String postedByName) {
        this.postedByName = postedByName;
    }

    public String getPostedByDepartment() {
        return postedByDepartment;
    }

    public void setPostedByDepartment(String postedByDepartment) {
        this.postedByDepartment = postedByDepartment;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(LocalDateTime updatedAt) {
        this.updatedAt = updatedAt;
    }
}


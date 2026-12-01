package com.kuet.kuet_connect.dto;

import com.kuet.kuet_connect.entity.Job;
import com.kuet.kuet_connect.entity.JobApplication;
import com.kuet.kuet_connect.entity.User;
import com.kuet.kuet_connect.entity.enums.ApplicationStatus;
import com.kuet.kuet_connect.entity.enums.JobStatus;

import java.time.LocalDateTime;

public class JobApplicationResponseDto {

    private Long id;
    private Long jobId;
    private String jobTitle;
    private String companyName;
    private String location;
    private JobStatus jobStatus;
    private Long studentId;
    private String studentName;
    private String studentDepartment;
    private String studentRollId;
    private String coverLetter;
    private String resumeFileName;
    private Long resumeFileSize;
    private ApplicationStatus status;
    private LocalDateTime appliedAt;
    private LocalDateTime updatedAt;

    public JobApplicationResponseDto() {
    }

    public static JobApplicationResponseDto fromEntity(JobApplication application) {
        JobApplicationResponseDto dto = new JobApplicationResponseDto();
        dto.setId(application.getId());
        dto.setCoverLetter(application.getCoverLetter());
        dto.setResumeFileName(application.getResumeFileName());
        dto.setResumeFileSize(application.getResumeFileSize());
        dto.setStatus(application.getStatus());
        dto.setAppliedAt(application.getAppliedAt());
        dto.setUpdatedAt(application.getUpdatedAt());

        Job job = application.getJob();
        if (job != null) {
            dto.setJobId(job.getId());
            dto.setJobTitle(job.getTitle());
            dto.setCompanyName(job.getCompanyName());
            dto.setLocation(job.getLocation());
            dto.setJobStatus(job.getStatus());
        }

        User student = application.getStudent();
        if (student != null) {
            dto.setStudentId(student.getId());
            dto.setStudentName(student.getFullName());
            dto.setStudentDepartment(student.getDepartment());
            dto.setStudentRollId(student.getStudentId());
        }

        return dto;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Long getJobId() {
        return jobId;
    }

    public void setJobId(Long jobId) {
        this.jobId = jobId;
    }

    public String getJobTitle() {
        return jobTitle;
    }

    public void setJobTitle(String jobTitle) {
        this.jobTitle = jobTitle;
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

    public JobStatus getJobStatus() {
        return jobStatus;
    }

    public void setJobStatus(JobStatus jobStatus) {
        this.jobStatus = jobStatus;
    }

    public Long getStudentId() {
        return studentId;
    }

    public void setStudentId(Long studentId) {
        this.studentId = studentId;
    }

    public String getStudentName() {
        return studentName;
    }

    public void setStudentName(String studentName) {
        this.studentName = studentName;
    }

    public String getStudentDepartment() {
        return studentDepartment;
    }

    public void setStudentDepartment(String studentDepartment) {
        this.studentDepartment = studentDepartment;
    }

    public String getStudentRollId() {
        return studentRollId;
    }

    public void setStudentRollId(String studentRollId) {
        this.studentRollId = studentRollId;
    }

    public String getCoverLetter() {
        return coverLetter;
    }

    public void setCoverLetter(String coverLetter) {
        this.coverLetter = coverLetter;
    }

    public String getResumeFileName() {
        return resumeFileName;
    }

    public void setResumeFileName(String resumeFileName) {
        this.resumeFileName = resumeFileName;
    }

    public Long getResumeFileSize() {
        return resumeFileSize;
    }

    public void setResumeFileSize(Long resumeFileSize) {
        this.resumeFileSize = resumeFileSize;
    }

    public ApplicationStatus getStatus() {
        return status;
    }

    public void setStatus(ApplicationStatus status) {
        this.status = status;
    }

    public LocalDateTime getAppliedAt() {
        return appliedAt;
    }

    public void setAppliedAt(LocalDateTime appliedAt) {
        this.appliedAt = appliedAt;
    }

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(LocalDateTime updatedAt) {
        this.updatedAt = updatedAt;
    }
}


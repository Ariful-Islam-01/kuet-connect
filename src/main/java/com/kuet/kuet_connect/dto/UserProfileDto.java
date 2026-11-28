package com.kuet.kuet_connect.dto;

import com.kuet.kuet_connect.entity.AlumniProfile;
import com.kuet.kuet_connect.entity.User;
import com.kuet.kuet_connect.entity.enums.UserStatus;

import java.util.Set;
import java.util.stream.Collectors;

public class UserProfileDto {
    private Long id;
    private String fullName;
    private String email;
    private String studentId;
    private String department;
    private UserStatus status;
    private Set<String> roles;

    // Alumni specific fields
    private boolean isAlumni;
    private boolean isVerified;
    private String batch;
    private Integer passingYear;
    private String degree;
    private String currentDesignation;
    private String currentCompany;
    private String industry;
    private String location;
    private String phoneNumber;
    private String linkedinUrl;
    private String githubUrl;
    private String bio;

    public static UserProfileDto fromEntity(User user) {
        UserProfileDto dto = new UserProfileDto();
        dto.setId(user.getId());
        dto.setFullName(user.getFullName());
        dto.setEmail(user.getEmail());
        dto.setStudentId(user.getStudentId());
        dto.setDepartment(user.getDepartment());
        dto.setStatus(user.getStatus());
        dto.setRoles(user.getRoles().stream().map(r -> r.getName().name()).collect(Collectors.toSet()));

        AlumniProfile ap = user.getAlumniProfile();
        if (ap != null) {
            dto.setAlumni(true);
            dto.setVerified(ap.isVerified());
            dto.setBatch(ap.getBatch());
            dto.setPassingYear(ap.getPassingYear());
            dto.setDegree(ap.getDegree());
            dto.setCurrentDesignation(ap.getCurrentDesignation());
            dto.setCurrentCompany(ap.getCurrentCompany());
            dto.setIndustry(ap.getIndustry());
            dto.setLocation(ap.getLocation());
            dto.setPhoneNumber(ap.getPhoneNumber());
            dto.setLinkedinUrl(ap.getLinkedinUrl());
            dto.setGithubUrl(ap.getGithubUrl());
            dto.setBio(ap.getBio());
        } else {
            dto.setAlumni(false);
        }

        return dto;
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getFullName() { return fullName; }
    public void setFullName(String fullName) { this.fullName = fullName; }
    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }
    public String getStudentId() { return studentId; }
    public void setStudentId(String studentId) { this.studentId = studentId; }
    public String getDepartment() { return department; }
    public void setDepartment(String department) { this.department = department; }
    public UserStatus getStatus() { return status; }
    public void setStatus(UserStatus status) { this.status = status; }
    public Set<String> getRoles() { return roles; }
    public void setRoles(Set<String> roles) { this.roles = roles; }
    public boolean isAlumni() { return isAlumni; }
    public void setAlumni(boolean alumni) { isAlumni = alumni; }
    public boolean isVerified() { return isVerified; }
    public void setVerified(boolean verified) { isVerified = verified; }
    public String getBatch() { return batch; }
    public void setBatch(String batch) { this.batch = batch; }
    public Integer getPassingYear() { return passingYear; }
    public void setPassingYear(Integer passingYear) { this.passingYear = passingYear; }
    public String getDegree() { return degree; }
    public void setDegree(String degree) { this.degree = degree; }
    public String getCurrentDesignation() { return currentDesignation; }
    public void setCurrentDesignation(String currentDesignation) { this.currentDesignation = currentDesignation; }
    public String getCurrentCompany() { return currentCompany; }
    public void setCurrentCompany(String currentCompany) { this.currentCompany = currentCompany; }
    public String getIndustry() { return industry; }
    public void setIndustry(String industry) { this.industry = industry; }
    public String getLocation() { return location; }
    public void setLocation(String location) { this.location = location; }
    public String getPhoneNumber() { return phoneNumber; }
    public void setPhoneNumber(String phoneNumber) { this.phoneNumber = phoneNumber; }
    public String getLinkedinUrl() { return linkedinUrl; }
    public void setLinkedinUrl(String linkedinUrl) { this.linkedinUrl = linkedinUrl; }
    public String getGithubUrl() { return githubUrl; }
    public void setGithubUrl(String githubUrl) { this.githubUrl = githubUrl; }
    public String getBio() { return bio; }
    public void setBio(String bio) { this.bio = bio; }
}

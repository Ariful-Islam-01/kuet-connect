package com.kuet.kuet_connect.dto;

import com.kuet.kuet_connect.entity.AlumniProfile;
import com.kuet.kuet_connect.entity.User;
import com.kuet.kuet_connect.entity.enums.PrivacyLevel;

public class AlumniPublicResponseDto {
    private Long id;
    private Long userId;
    private String fullName;
    private String email;
    private String department;
    private String studentId;
    private Integer passingYear;
    private String batch;
    private String degree;
    private String currentDesignation;
    private String currentCompany;
    private String industry;
    private String location;
    private String phoneNumber;
    private String linkedinUrl;
    private String githubUrl;
    private String bio;
    private String profileImageUrl;
    private boolean verified;
    private PrivacyLevel privacyLevel;

    public static AlumniPublicResponseDto fromEntity(AlumniProfile profile, boolean isMemberOrAdmin) {
        if (profile == null) return null;
        User user = profile.getUser();

        AlumniPublicResponseDto dto = new AlumniPublicResponseDto();
        dto.setId(profile.getId());
        if (user != null) {
            dto.setUserId(user.getId());
            dto.setFullName(user.getFullName());
            dto.setDepartment(user.getDepartment());
            // Mask or reveal contact information based on privacy level and authentication status
            if (isMemberOrAdmin || profile.getPrivacyLevel() == PrivacyLevel.PUBLIC) {
                dto.setEmail(user.getEmail());
                dto.setStudentId(user.getStudentId());
                dto.setPhoneNumber(profile.getPhoneNumber());
            }
        }

        dto.setPassingYear(profile.getPassingYear());
        dto.setBatch(profile.getBatch());
        dto.setDegree(profile.getDegree());
        dto.setCurrentDesignation(profile.getCurrentDesignation());
        dto.setCurrentCompany(profile.getCurrentCompany());
        dto.setIndustry(profile.getIndustry());
        dto.setLocation(profile.getLocation());
        dto.setLinkedinUrl(profile.getLinkedinUrl());
        dto.setGithubUrl(profile.getGithubUrl());
        dto.setBio(profile.getBio());
        dto.setProfileImageUrl(profile.getProfileImageUrl());
        dto.setVerified(profile.isVerified());
        dto.setPrivacyLevel(profile.getPrivacyLevel());

        return dto;
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Long getUserId() { return userId; }
    public void setUserId(Long userId) { this.userId = userId; }
    public String getFullName() { return fullName; }
    public void setFullName(String fullName) { this.fullName = fullName; }
    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }
    public String getDepartment() { return department; }
    public void setDepartment(String department) { this.department = department; }
    public String getStudentId() { return studentId; }
    public void setStudentId(String studentId) { this.studentId = studentId; }
    public Integer getPassingYear() { return passingYear; }
    public void setPassingYear(Integer passingYear) { this.passingYear = passingYear; }
    public String getBatch() { return batch; }
    public void setBatch(String batch) { this.batch = batch; }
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
    public String getProfileImageUrl() { return profileImageUrl; }
    public void setProfileImageUrl(String profileImageUrl) { this.profileImageUrl = profileImageUrl; }
    public boolean isVerified() { return verified; }
    public void setVerified(boolean verified) { this.verified = verified; }
    public PrivacyLevel getPrivacyLevel() { return privacyLevel; }
    public void setPrivacyLevel(PrivacyLevel privacyLevel) { this.privacyLevel = privacyLevel; }
}

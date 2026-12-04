package com.kuet.kuet_connect.dto;

import jakarta.validation.constraints.NotBlank;

public class JobApplicationRequestDto {

    @NotBlank(message = "Cover letter is required")
    private String coverLetter;

    public JobApplicationRequestDto() {
    }

    public String getCoverLetter() {
        return coverLetter;
    }

    public void setCoverLetter(String coverLetter) {
        this.coverLetter = coverLetter;
    }
}


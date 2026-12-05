package com.kuet.kuet_connect.dto;

import com.kuet.kuet_connect.entity.enums.ApplicationStatus;
import jakarta.validation.constraints.NotNull;

public class ApplicationStatusUpdateDto {

    @NotNull(message = "Application status is required")
    private ApplicationStatus status;

    public ApplicationStatusUpdateDto() {
    }

    public ApplicationStatus getStatus() {
        return status;
    }

    public void setStatus(ApplicationStatus status) {
        this.status = status;
    }
}


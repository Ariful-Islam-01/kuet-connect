package com.kuet.kuet_connect.entity.enums;

public enum NotificationType {
    ALUMNI_VERIFICATION_APPROVED("Verification Approved"),
    ALUMNI_VERIFICATION_REJECTED("Verification Rejected"),
    JOB_APPLICATION_RECEIVED("New Job Application"),
    JOB_APPLICATION_STATUS_UPDATED("Application Status Updated"),
    EVENT_REGISTRATION_CONFIRMED("Event Registration Confirmed"),
    EVENT_REGISTRATION_CANCELLED("Event Registration Cancelled");

    private final String displayName;

    NotificationType(String displayName) {
        this.displayName = displayName;
    }

    public String getDisplayName() {
        return displayName;
    }
}

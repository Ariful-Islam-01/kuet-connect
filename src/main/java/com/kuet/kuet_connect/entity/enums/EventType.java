package com.kuet.kuet_connect.entity.enums;

public enum EventType {
    SEMINAR("Seminar"),
    WORKSHOP("Workshop"),
    WEBINAR("Webinar"),
    NETWORKING("Networking"),
    CAREER_FAIR("Career Fair"),
    REUNION("Reunion"),
    OTHER("Other");

    private final String displayName;

    EventType(String displayName) {
        this.displayName = displayName;
    }

    public String getDisplayName() {
        return displayName;
    }
}

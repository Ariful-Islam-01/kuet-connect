package com.kuet.kuet_connect.entity.enums;

public enum PostStatus {
    DRAFT("Draft"),
    PUBLISHED("Published");

    private final String displayName;

    PostStatus(String displayName) {
        this.displayName = displayName;
    }

    public String getDisplayName() {
        return displayName;
    }
}

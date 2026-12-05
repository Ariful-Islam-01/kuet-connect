package com.kuet.kuet_connect.entity.enums;

public enum PostCategory {
    CAREER_ADVICE("Career Advice"),
    INTERVIEW_PREP("Interview Prep"),
    ALUMNI_STORY("Alumni Story"),
    INDUSTRY_INSIGHTS("Industry Insights"),
    CAMPUS_NEWS("Campus News"),
    GENERAL("General");

    private final String displayName;

    PostCategory(String displayName) {
        this.displayName = displayName;
    }

    public String getDisplayName() {
        return displayName;
    }
}

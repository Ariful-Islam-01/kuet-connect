package com.kuet.kuet_connect.dto;

import com.kuet.kuet_connect.entity.enums.PostCategory;
import com.kuet.kuet_connect.entity.enums.PostStatus;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public class KnowledgePostRequestDto {

    @NotBlank(message = "Post title is required")
    @Size(max = 180, message = "Title must not exceed 180 characters")
    private String title;

    @Size(max = 400, message = "Summary must not exceed 400 characters")
    private String summary;

    @NotBlank(message = "Post content is required")
    private String content;

    @NotNull(message = "Category is required")
    private PostCategory category;

    private PostStatus status = PostStatus.DRAFT;

    public KnowledgePostRequestDto() {
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getSummary() {
        return summary;
    }

    public void setSummary(String summary) {
        this.summary = summary;
    }

    public String getContent() {
        return content;
    }

    public void setContent(String content) {
        this.content = content;
    }

    public PostCategory getCategory() {
        return category;
    }

    public void setCategory(PostCategory category) {
        this.category = category;
    }

    public PostStatus getStatus() {
        return status;
    }

    public void setStatus(PostStatus status) {
        this.status = status;
    }
}

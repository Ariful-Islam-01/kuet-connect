package com.kuet.kuet_connect.dto;

import com.kuet.kuet_connect.entity.KnowledgePost;
import com.kuet.kuet_connect.entity.User;
import com.kuet.kuet_connect.entity.enums.PostCategory;
import com.kuet.kuet_connect.entity.enums.PostStatus;

import java.time.LocalDateTime;

public class KnowledgePostResponseDto {

    private Long id;
    private String title;
    private String summary;
    private String content;
    private PostCategory category;
    private String categoryDisplay;
    private PostStatus status;
    private Long authorId;
    private String authorName;
    private String authorDepartment;
    private LocalDateTime publishedAt;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    public KnowledgePostResponseDto() {
    }

    public static KnowledgePostResponseDto fromEntity(KnowledgePost post) {
        KnowledgePostResponseDto dto = new KnowledgePostResponseDto();
        dto.setId(post.getId());
        dto.setTitle(post.getTitle());
        dto.setSummary(post.getSummary());
        dto.setContent(post.getContent());
        dto.setCategory(post.getCategory());
        dto.setCategoryDisplay(post.getCategory() != null ? post.getCategory().getDisplayName() : null);
        dto.setStatus(post.getStatus());
        dto.setPublishedAt(post.getPublishedAt());
        dto.setCreatedAt(post.getCreatedAt());
        dto.setUpdatedAt(post.getUpdatedAt());

        User author = post.getAuthor();
        if (author != null) {
            dto.setAuthorId(author.getId());
            dto.setAuthorName(author.getFullName());
            dto.setAuthorDepartment(author.getDepartment());
        }
        return dto;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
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

    public String getCategoryDisplay() {
        return categoryDisplay;
    }

    public void setCategoryDisplay(String categoryDisplay) {
        this.categoryDisplay = categoryDisplay;
    }

    public PostStatus getStatus() {
        return status;
    }

    public void setStatus(PostStatus status) {
        this.status = status;
    }

    public Long getAuthorId() {
        return authorId;
    }

    public void setAuthorId(Long authorId) {
        this.authorId = authorId;
    }

    public String getAuthorName() {
        return authorName;
    }

    public void setAuthorName(String authorName) {
        this.authorName = authorName;
    }

    public String getAuthorDepartment() {
        return authorDepartment;
    }

    public void setAuthorDepartment(String authorDepartment) {
        this.authorDepartment = authorDepartment;
    }

    public LocalDateTime getPublishedAt() {
        return publishedAt;
    }

    public void setPublishedAt(LocalDateTime publishedAt) {
        this.publishedAt = publishedAt;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(LocalDateTime updatedAt) {
        this.updatedAt = updatedAt;
    }
}

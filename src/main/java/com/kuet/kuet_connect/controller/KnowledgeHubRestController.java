package com.kuet.kuet_connect.controller;

import com.kuet.kuet_connect.dto.AnnouncementRequestDto;
import com.kuet.kuet_connect.dto.AnnouncementResponseDto;
import com.kuet.kuet_connect.dto.KnowledgePostRequestDto;
import com.kuet.kuet_connect.dto.KnowledgePostResponseDto;
import com.kuet.kuet_connect.entity.enums.PostCategory;
import com.kuet.kuet_connect.service.AnnouncementService;
import com.kuet.kuet_connect.service.KnowledgePostService;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
public class KnowledgeHubRestController {

    private final KnowledgePostService postService;
    private final AnnouncementService announcementService;

    public KnowledgeHubRestController(KnowledgePostService postService,
                                      AnnouncementService announcementService) {
        this.postService = postService;
        this.announcementService = announcementService;
    }

    @GetMapping("/api/knowledge")
    public ResponseEntity<Page<KnowledgePostResponseDto>> listPublishedPosts(
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) PostCategory category,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {
        Pageable pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "publishedAt"));
        return ResponseEntity.ok(postService.searchPublishedPosts(keyword, category, pageable));
    }

    @GetMapping("/api/knowledge/{id}")
    public ResponseEntity<KnowledgePostResponseDto> getPost(@PathVariable Long id) {
        return ResponseEntity.ok(postService.getPostById(id));
    }

    @PostMapping("/api/knowledge")
    @PreAuthorize("hasRole('ADMIN') or (hasRole('ALUMNI') and @securityUtils.isCurrentAlumniVerified())")
    public ResponseEntity<KnowledgePostResponseDto> createPost(@Valid @RequestBody KnowledgePostRequestDto dto) {
        return ResponseEntity.status(HttpStatus.CREATED).body(postService.createPost(dto));
    }

    @PutMapping("/api/knowledge/{id}")
    @PreAuthorize("hasAnyRole('ALUMNI', 'ADMIN')")
    public ResponseEntity<KnowledgePostResponseDto> updatePost(@PathVariable Long id,
                                                               @Valid @RequestBody KnowledgePostRequestDto dto) {
        return ResponseEntity.ok(postService.updatePost(id, dto));
    }

    @PatchMapping("/api/knowledge/{id}/publish")
    @PreAuthorize("hasAnyRole('ALUMNI', 'ADMIN')")
    public ResponseEntity<KnowledgePostResponseDto> publishPost(@PathVariable Long id) {
        return ResponseEntity.ok(postService.publishPost(id));
    }

    @PatchMapping("/api/knowledge/{id}/unpublish")
    @PreAuthorize("hasAnyRole('ALUMNI', 'ADMIN')")
    public ResponseEntity<KnowledgePostResponseDto> unpublishPost(@PathVariable Long id) {
        return ResponseEntity.ok(postService.unpublishPost(id));
    }

    @DeleteMapping("/api/knowledge/{id}")
    @PreAuthorize("hasAnyRole('ALUMNI', 'ADMIN')")
    public ResponseEntity<Void> deletePost(@PathVariable Long id) {
        postService.deletePost(id);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/api/knowledge/my-posts")
    @PreAuthorize("hasAnyRole('ALUMNI', 'ADMIN')")
    public ResponseEntity<Page<KnowledgePostResponseDto>> myPosts(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {
        return ResponseEntity.ok(postService.getMyPosts(PageRequest.of(page, size)));
    }

    @GetMapping("/api/announcements")
    public ResponseEntity<Page<AnnouncementResponseDto>> listPublishedAnnouncements(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {
        return ResponseEntity.ok(announcementService.getPublishedAnnouncements(PageRequest.of(page, size)));
    }

    @GetMapping("/api/announcements/{id}")
    public ResponseEntity<AnnouncementResponseDto> getAnnouncement(@PathVariable Long id) {
        return ResponseEntity.ok(announcementService.getAnnouncementById(id));
    }

    @PostMapping("/api/announcements")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<AnnouncementResponseDto> createAnnouncement(@Valid @RequestBody AnnouncementRequestDto dto) {
        return ResponseEntity.status(HttpStatus.CREATED).body(announcementService.createAnnouncement(dto));
    }

    @PatchMapping("/api/announcements/{id}/publish")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<AnnouncementResponseDto> publishAnnouncement(@PathVariable Long id) {
        return ResponseEntity.ok(announcementService.publishAnnouncement(id));
    }
}

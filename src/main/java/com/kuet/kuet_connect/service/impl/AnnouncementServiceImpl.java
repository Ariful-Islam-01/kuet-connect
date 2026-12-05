package com.kuet.kuet_connect.service.impl;

import com.kuet.kuet_connect.dto.AnnouncementRequestDto;
import com.kuet.kuet_connect.dto.AnnouncementResponseDto;
import com.kuet.kuet_connect.entity.Announcement;
import com.kuet.kuet_connect.entity.User;
import com.kuet.kuet_connect.entity.enums.PostStatus;
import com.kuet.kuet_connect.exception.BadRequestException;
import com.kuet.kuet_connect.exception.ResourceNotFoundException;
import com.kuet.kuet_connect.repository.AnnouncementRepository;
import com.kuet.kuet_connect.repository.UserRepository;
import com.kuet.kuet_connect.security.SecurityUtils;
import com.kuet.kuet_connect.service.AnnouncementService;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

@Service
public class AnnouncementServiceImpl implements AnnouncementService {

    private final AnnouncementRepository announcementRepository;
    private final UserRepository userRepository;
    private final SecurityUtils securityUtils;

    public AnnouncementServiceImpl(AnnouncementRepository announcementRepository,
                                   UserRepository userRepository,
                                   SecurityUtils securityUtils) {
        this.announcementRepository = announcementRepository;
        this.userRepository = userRepository;
        this.securityUtils = securityUtils;
    }

    @Override
    @Transactional
    public AnnouncementResponseDto createAnnouncement(AnnouncementRequestDto dto) {
        Long currentUserId = securityUtils.getCurrentUserId()
                .orElseThrow(() -> new AccessDeniedException("Authentication is required."));

        if (!securityUtils.hasRole("ADMIN")) {
            throw new AccessDeniedException("Only administrators can manage announcements.");
        }

        validateRequest(dto);

        User admin = userRepository.findById(currentUserId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found with ID: " + currentUserId));

        Announcement announcement = new Announcement();
        announcement.setTitle(dto.getTitle().trim());
        announcement.setContent(dto.getContent().trim());
        announcement.setPinned(dto.isPinned());
        PostStatus targetStatus = dto.getStatus() != null ? dto.getStatus() : PostStatus.DRAFT;
        announcement.setStatus(targetStatus);
        if (targetStatus == PostStatus.PUBLISHED) {
            announcement.setPublishedAt(LocalDateTime.now());
        }
        announcement.setCreatedBy(admin);

        return AnnouncementResponseDto.fromEntity(announcementRepository.save(announcement));
    }

    @Override
    @Transactional
    public AnnouncementResponseDto updateAnnouncement(Long id, AnnouncementRequestDto dto) {
        if (!securityUtils.hasRole("ADMIN")) {
            throw new AccessDeniedException("Only administrators can manage announcements.");
        }
        validateRequest(dto);

        Announcement announcement = findOrThrow(id);
        announcement.setTitle(dto.getTitle().trim());
        announcement.setContent(dto.getContent().trim());
        announcement.setPinned(dto.isPinned());

        if (dto.getStatus() != null) {
            announcement.setStatus(dto.getStatus());
            if (dto.getStatus() == PostStatus.PUBLISHED && announcement.getPublishedAt() == null) {
                announcement.setPublishedAt(LocalDateTime.now());
            }
        }

        return AnnouncementResponseDto.fromEntity(announcementRepository.save(announcement));
    }

    @Override
    @Transactional
    public AnnouncementResponseDto publishAnnouncement(Long id) {
        if (!securityUtils.hasRole("ADMIN")) {
            throw new AccessDeniedException("Only administrators can publish announcements.");
        }
        Announcement announcement = findOrThrow(id);
        announcement.setStatus(PostStatus.PUBLISHED);
        if (announcement.getPublishedAt() == null) {
            announcement.setPublishedAt(LocalDateTime.now());
        }
        return AnnouncementResponseDto.fromEntity(announcementRepository.save(announcement));
    }

    @Override
    @Transactional
    public AnnouncementResponseDto unpublishAnnouncement(Long id) {
        if (!securityUtils.hasRole("ADMIN")) {
            throw new AccessDeniedException("Only administrators can unpublish announcements.");
        }
        Announcement announcement = findOrThrow(id);
        announcement.setStatus(PostStatus.DRAFT);
        return AnnouncementResponseDto.fromEntity(announcementRepository.save(announcement));
    }

    @Override
    @Transactional(readOnly = true)
    public AnnouncementResponseDto getAnnouncementById(Long id) {
        Announcement announcement = findOrThrow(id);
        if (announcement.getStatus() == PostStatus.DRAFT && !securityUtils.hasRole("ADMIN")) {
            throw new AccessDeniedException("You are not authorized to view draft announcements.");
        }
        return AnnouncementResponseDto.fromEntity(announcement);
    }

    @Override
    @Transactional(readOnly = true)
    public AnnouncementRequestDto getAnnouncementForEdit(Long id) {
        if (!securityUtils.hasRole("ADMIN")) {
            throw new AccessDeniedException("Only administrators can edit announcements.");
        }
        Announcement announcement = findOrThrow(id);
        AnnouncementRequestDto dto = new AnnouncementRequestDto();
        dto.setTitle(announcement.getTitle());
        dto.setContent(announcement.getContent());
        dto.setPinned(announcement.isPinned());
        dto.setStatus(announcement.getStatus());
        return dto;
    }

    @Override
    @Transactional(readOnly = true)
    public Page<AnnouncementResponseDto> getPublishedAnnouncements(Pageable pageable) {
        return announcementRepository.findByStatusOrderByPinnedDescPublishedAtDesc(PostStatus.PUBLISHED, pageable)
                .map(AnnouncementResponseDto::fromEntity);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<AnnouncementResponseDto> getAllAnnouncements(PostStatus status, Pageable pageable) {
        if (!securityUtils.hasRole("ADMIN")) {
            throw new AccessDeniedException("Only administrators can view all announcements.");
        }
        Specification<Announcement> spec = (root, query, cb) ->
                status != null ? cb.equal(root.get("status"), status) : cb.conjunction();
        return announcementRepository.findAll(spec, pageable).map(AnnouncementResponseDto::fromEntity);
    }

    @Override
    @Transactional
    public void deleteAnnouncement(Long id) {
        if (!securityUtils.hasRole("ADMIN")) {
            throw new AccessDeniedException("Only administrators can delete announcements.");
        }
        Announcement announcement = findOrThrow(id);
        announcementRepository.delete(announcement);
    }

    private Announcement findOrThrow(Long id) {
        return announcementRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Announcement not found with ID: " + id));
    }

    private void validateRequest(AnnouncementRequestDto dto) {
        if (dto == null) {
            throw new BadRequestException("Announcement details are required.");
        }
        if (dto.getTitle() == null || dto.getTitle().isBlank()) {
            throw new BadRequestException("Announcement title is required.");
        }
        if (dto.getContent() == null || dto.getContent().isBlank()) {
            throw new BadRequestException("Announcement content is required.");
        }
    }
}

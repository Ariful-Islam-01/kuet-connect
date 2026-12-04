package com.kuet.kuet_connect.service;

import com.kuet.kuet_connect.dto.AnnouncementRequestDto;
import com.kuet.kuet_connect.dto.AnnouncementResponseDto;
import com.kuet.kuet_connect.entity.enums.PostStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

public interface AnnouncementService {

    AnnouncementResponseDto createAnnouncement(AnnouncementRequestDto dto);

    AnnouncementResponseDto updateAnnouncement(Long id, AnnouncementRequestDto dto);

    AnnouncementResponseDto publishAnnouncement(Long id);

    AnnouncementResponseDto unpublishAnnouncement(Long id);

    AnnouncementResponseDto getAnnouncementById(Long id);

    AnnouncementRequestDto getAnnouncementForEdit(Long id);

    Page<AnnouncementResponseDto> getPublishedAnnouncements(Pageable pageable);

    Page<AnnouncementResponseDto> getAllAnnouncements(PostStatus status, Pageable pageable);

    void deleteAnnouncement(Long id);
}

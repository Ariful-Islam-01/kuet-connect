package com.kuet.kuet_connect.unit;

import com.kuet.kuet_connect.dto.AnnouncementRequestDto;
import com.kuet.kuet_connect.dto.AnnouncementResponseDto;
import com.kuet.kuet_connect.entity.Announcement;
import com.kuet.kuet_connect.entity.User;
import com.kuet.kuet_connect.entity.enums.PostStatus;
import com.kuet.kuet_connect.repository.AnnouncementRepository;
import com.kuet.kuet_connect.repository.UserRepository;
import com.kuet.kuet_connect.security.SecurityUtils;
import com.kuet.kuet_connect.service.impl.AnnouncementServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.access.AccessDeniedException;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AnnouncementServiceTest {

    @Mock
    private AnnouncementRepository announcementRepository;

    @Mock
    private UserRepository userRepository;

    @Mock
    private SecurityUtils securityUtils;

    @InjectMocks
    private AnnouncementServiceImpl announcementService;

    private User admin;
    private AnnouncementRequestDto requestDto;

    @BeforeEach
    void setUp() {
        admin = new User();
        admin.setId(1L);
        admin.setFullName("KUET Admin");

        requestDto = new AnnouncementRequestDto();
        requestDto.setTitle("Convocation Registration Open");
        requestDto.setContent("Details for upcoming convocation.");
        requestDto.setPinned(true);
        requestDto.setStatus(PostStatus.DRAFT);
    }

    @Test
    @DisplayName("Admin can create a draft announcement")
    void createAnnouncement_admin_succeeds() {
        when(securityUtils.getCurrentUserId()).thenReturn(Optional.of(1L));
        when(securityUtils.hasRole("ADMIN")).thenReturn(true);
        when(userRepository.findById(1L)).thenReturn(Optional.of(admin));
        when(announcementRepository.save(any(Announcement.class))).thenAnswer(inv -> {
            Announcement a = inv.getArgument(0);
            a.setId(10L);
            return a;
        });

        AnnouncementResponseDto result = announcementService.createAnnouncement(requestDto);

        assertEquals(10L, result.getId());
        assertEquals(PostStatus.DRAFT, result.getStatus());
        assertNull(result.getPublishedAt());
        assertTrue(result.isPinned());
    }

    @Test
    @DisplayName("Non-admin cannot create an announcement")
    void createAnnouncement_nonAdmin_throwsAccessDenied() {
        when(securityUtils.getCurrentUserId()).thenReturn(Optional.of(2L));
        when(securityUtils.hasRole("ADMIN")).thenReturn(false);

        assertThrows(AccessDeniedException.class, () -> announcementService.createAnnouncement(requestDto));
        verify(announcementRepository, never()).save(any());
    }

    @Test
    @DisplayName("Draft announcement cannot be viewed by non-admin")
    void getAnnouncementById_draftNonAdmin_throwsAccessDenied() {
        Announcement draft = new Announcement();
        draft.setId(5L);
        draft.setStatus(PostStatus.DRAFT);

        when(announcementRepository.findById(5L)).thenReturn(Optional.of(draft));
        when(securityUtils.hasRole("ADMIN")).thenReturn(false);

        assertThrows(AccessDeniedException.class, () -> announcementService.getAnnouncementById(5L));
    }

    @Test
    @DisplayName("Admin can publish a draft announcement")
    void publishAnnouncement_admin_setsPublished() {
        Announcement draft = new Announcement();
        draft.setId(5L);
        draft.setTitle("Notice");
        draft.setContent("Body");
        draft.setStatus(PostStatus.DRAFT);
        draft.setCreatedBy(admin);

        when(securityUtils.hasRole("ADMIN")).thenReturn(true);
        when(announcementRepository.findById(5L)).thenReturn(Optional.of(draft));
        when(announcementRepository.save(any(Announcement.class))).thenAnswer(inv -> inv.getArgument(0));

        AnnouncementResponseDto result = announcementService.publishAnnouncement(5L);

        assertEquals(PostStatus.PUBLISHED, result.getStatus());
        assertNotNull(result.getPublishedAt());
    }
}

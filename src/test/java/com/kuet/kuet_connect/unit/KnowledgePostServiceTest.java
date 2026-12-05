package com.kuet.kuet_connect.unit;

import com.kuet.kuet_connect.dto.KnowledgePostRequestDto;
import com.kuet.kuet_connect.dto.KnowledgePostResponseDto;
import com.kuet.kuet_connect.entity.KnowledgePost;
import com.kuet.kuet_connect.entity.User;
import com.kuet.kuet_connect.entity.enums.PostCategory;
import com.kuet.kuet_connect.entity.enums.PostStatus;
import com.kuet.kuet_connect.repository.KnowledgePostRepository;
import com.kuet.kuet_connect.repository.UserRepository;
import com.kuet.kuet_connect.security.SecurityUtils;
import com.kuet.kuet_connect.service.impl.KnowledgePostServiceImpl;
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
class KnowledgePostServiceTest {

    @Mock
    private KnowledgePostRepository postRepository;

    @Mock
    private UserRepository userRepository;

    @Mock
    private SecurityUtils securityUtils;

    @InjectMocks
    private KnowledgePostServiceImpl postService;

    private User verifiedAlumni;
    private KnowledgePostRequestDto requestDto;

    @BeforeEach
    void setUp() {
        verifiedAlumni = new User();
        verifiedAlumni.setId(10L);
        verifiedAlumni.setFullName("Tanvir Ahmed");
        verifiedAlumni.setDepartment("CSE");

        requestDto = new KnowledgePostRequestDto();
        requestDto.setTitle("Cracking System Design Interviews");
        requestDto.setSummary("Key concepts for backend engineers.");
        requestDto.setContent("Start with requirements, capacity estimation, and data modeling...");
        requestDto.setCategory(PostCategory.INTERVIEW_PREP);
        requestDto.setStatus(PostStatus.PUBLISHED);
    }

    @Test
    @DisplayName("Verified alumni can create and publish a knowledge post")
    void createPost_verifiedAlumniPublished_succeeds() {
        when(securityUtils.getCurrentUserId()).thenReturn(Optional.of(10L));
        when(securityUtils.hasRole("ADMIN")).thenReturn(false);
        when(securityUtils.hasRole("ALUMNI")).thenReturn(true);
        when(securityUtils.isCurrentAlumniVerified()).thenReturn(true);
        when(userRepository.findById(10L)).thenReturn(Optional.of(verifiedAlumni));
        when(postRepository.save(any(KnowledgePost.class))).thenAnswer(inv -> {
            KnowledgePost p = inv.getArgument(0);
            p.setId(100L);
            return p;
        });

        KnowledgePostResponseDto result = postService.createPost(requestDto);

        assertEquals(100L, result.getId());
        assertEquals(PostStatus.PUBLISHED, result.getStatus());
        assertEquals(PostCategory.INTERVIEW_PREP, result.getCategory());
        assertNotNull(result.getPublishedAt());
    }

    @Test
    @DisplayName("Unverified alumni cannot create a knowledge post")
    void createPost_unverifiedAlumni_throwsAccessDenied() {
        when(securityUtils.getCurrentUserId()).thenReturn(Optional.of(10L));
        when(securityUtils.hasRole("ADMIN")).thenReturn(false);
        when(securityUtils.hasRole("ALUMNI")).thenReturn(true);
        when(securityUtils.isCurrentAlumniVerified()).thenReturn(false);

        assertThrows(AccessDeniedException.class, () -> postService.createPost(requestDto));
        verify(postRepository, never()).save(any());
    }

    @Test
    @DisplayName("Draft post cannot be viewed by another user")
    void getPostById_draftByOtherUser_throwsAccessDenied() {
        KnowledgePost draft = new KnowledgePost();
        draft.setId(50L);
        draft.setStatus(PostStatus.DRAFT);
        draft.setAuthor(verifiedAlumni);

        when(postRepository.findById(50L)).thenReturn(Optional.of(draft));
        when(securityUtils.getCurrentUserId()).thenReturn(Optional.of(99L));
        when(securityUtils.hasRole("ADMIN")).thenReturn(false);

        assertThrows(AccessDeniedException.class, () -> postService.getPostById(50L));
    }

    @Test
    @DisplayName("Author can publish their own draft post")
    void publishPost_author_setsPublished() {
        KnowledgePost draft = new KnowledgePost();
        draft.setId(50L);
        draft.setTitle("Draft Title");
        draft.setContent("Content");
        draft.setCategory(PostCategory.CAREER_ADVICE);
        draft.setStatus(PostStatus.DRAFT);
        draft.setAuthor(verifiedAlumni);

        when(postRepository.findById(50L)).thenReturn(Optional.of(draft));
        when(securityUtils.getCurrentUserId()).thenReturn(Optional.of(10L));
        when(securityUtils.hasRole("ADMIN")).thenReturn(false);
        when(postRepository.save(any(KnowledgePost.class))).thenAnswer(inv -> inv.getArgument(0));

        KnowledgePostResponseDto result = postService.publishPost(50L);

        assertEquals(PostStatus.PUBLISHED, result.getStatus());
        assertNotNull(result.getPublishedAt());
    }
}

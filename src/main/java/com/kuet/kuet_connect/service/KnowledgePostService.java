package com.kuet.kuet_connect.service;

import com.kuet.kuet_connect.dto.KnowledgePostRequestDto;
import com.kuet.kuet_connect.dto.KnowledgePostResponseDto;
import com.kuet.kuet_connect.entity.enums.PostCategory;
import com.kuet.kuet_connect.entity.enums.PostStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

public interface KnowledgePostService {

    KnowledgePostResponseDto createPost(KnowledgePostRequestDto dto);

    KnowledgePostResponseDto updatePost(Long id, KnowledgePostRequestDto dto);

    KnowledgePostResponseDto publishPost(Long id);

    KnowledgePostResponseDto unpublishPost(Long id);

    KnowledgePostResponseDto getPostById(Long id);

    KnowledgePostRequestDto getPostForEdit(Long id);

    Page<KnowledgePostResponseDto> searchPublishedPosts(String keyword, PostCategory category, Pageable pageable);

    Page<KnowledgePostResponseDto> getMyPosts(Pageable pageable);

    Page<KnowledgePostResponseDto> getAllPostsForAdmin(String keyword, PostCategory category, PostStatus status, Pageable pageable);

    void deletePost(Long id);
}

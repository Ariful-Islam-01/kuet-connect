package com.kuet.kuet_connect.service.impl;

import com.kuet.kuet_connect.dto.KnowledgePostRequestDto;
import com.kuet.kuet_connect.dto.KnowledgePostResponseDto;
import com.kuet.kuet_connect.entity.KnowledgePost;
import com.kuet.kuet_connect.entity.User;
import com.kuet.kuet_connect.entity.enums.PostCategory;
import com.kuet.kuet_connect.entity.enums.PostStatus;
import com.kuet.kuet_connect.exception.BadRequestException;
import com.kuet.kuet_connect.exception.ResourceNotFoundException;
import com.kuet.kuet_connect.repository.KnowledgePostRepository;
import com.kuet.kuet_connect.repository.UserRepository;
import com.kuet.kuet_connect.security.SecurityUtils;
import com.kuet.kuet_connect.service.KnowledgePostService;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Service
public class KnowledgePostServiceImpl implements KnowledgePostService {

    private final KnowledgePostRepository postRepository;
    private final UserRepository userRepository;
    private final SecurityUtils securityUtils;

    public KnowledgePostServiceImpl(KnowledgePostRepository postRepository,
                                    UserRepository userRepository,
                                    SecurityUtils securityUtils) {
        this.postRepository = postRepository;
        this.userRepository = userRepository;
        this.securityUtils = securityUtils;
    }

    @Override
    @Transactional
    public KnowledgePostResponseDto createPost(KnowledgePostRequestDto dto) {
        Long currentUserId = securityUtils.getCurrentUserId()
                .orElseThrow(() -> new AccessDeniedException("Authentication is required to create a post."));

        boolean isAdmin = securityUtils.hasRole("ADMIN");
        boolean isVerifiedAlumni = securityUtils.hasRole("ALUMNI") && securityUtils.isCurrentAlumniVerified();
        if (!isAdmin && !isVerifiedAlumni) {
            throw new AccessDeniedException("Only verified alumni or administrators can author knowledge posts.");
        }

        validateRequest(dto);

        User author = userRepository.findById(currentUserId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found with ID: " + currentUserId));

        KnowledgePost post = new KnowledgePost();
        applyDto(post, dto);
        PostStatus targetStatus = dto.getStatus() != null ? dto.getStatus() : PostStatus.DRAFT;
        post.setStatus(targetStatus);
        if (targetStatus == PostStatus.PUBLISHED) {
            post.setPublishedAt(LocalDateTime.now());
        }
        post.setAuthor(author);

        return KnowledgePostResponseDto.fromEntity(postRepository.save(post));
    }

    @Override
    @Transactional
    public KnowledgePostResponseDto updatePost(Long id, KnowledgePostRequestDto dto) {
        KnowledgePost post = findOrThrow(id);
        verifyAuthorOrAdmin(post);
        validateRequest(dto);

        applyDto(post, dto);
        if (dto.getStatus() != null) {
            post.setStatus(dto.getStatus());
            if (dto.getStatus() == PostStatus.PUBLISHED && post.getPublishedAt() == null) {
                post.setPublishedAt(LocalDateTime.now());
            }
        }

        return KnowledgePostResponseDto.fromEntity(postRepository.save(post));
    }

    @Override
    @Transactional
    public KnowledgePostResponseDto publishPost(Long id) {
        KnowledgePost post = findOrThrow(id);
        verifyAuthorOrAdmin(post);
        post.setStatus(PostStatus.PUBLISHED);
        if (post.getPublishedAt() == null) {
            post.setPublishedAt(LocalDateTime.now());
        }
        return KnowledgePostResponseDto.fromEntity(postRepository.save(post));
    }

    @Override
    @Transactional
    public KnowledgePostResponseDto unpublishPost(Long id) {
        KnowledgePost post = findOrThrow(id);
        verifyAuthorOrAdmin(post);
        post.setStatus(PostStatus.DRAFT);
        return KnowledgePostResponseDto.fromEntity(postRepository.save(post));
    }

    @Override
    @Transactional(readOnly = true)
    public KnowledgePostResponseDto getPostById(Long id) {
        KnowledgePost post = findOrThrow(id);
        if (post.getStatus() == PostStatus.DRAFT) {
            verifyAuthorOrAdmin(post);
        }
        return KnowledgePostResponseDto.fromEntity(post);
    }

    @Override
    @Transactional(readOnly = true)
    public KnowledgePostRequestDto getPostForEdit(Long id) {
        KnowledgePost post = findOrThrow(id);
        verifyAuthorOrAdmin(post);

        KnowledgePostRequestDto dto = new KnowledgePostRequestDto();
        dto.setTitle(post.getTitle());
        dto.setSummary(post.getSummary());
        dto.setContent(post.getContent());
        dto.setCategory(post.getCategory());
        dto.setStatus(post.getStatus());
        return dto;
    }

    @Override
    @Transactional(readOnly = true)
    public Page<KnowledgePostResponseDto> searchPublishedPosts(String keyword, PostCategory category, Pageable pageable) {
        Specification<KnowledgePost> spec = buildSpec(keyword, category, PostStatus.PUBLISHED);
        return postRepository.findAll(spec, pageable).map(KnowledgePostResponseDto::fromEntity);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<KnowledgePostResponseDto> getMyPosts(Pageable pageable) {
        Long currentUserId = securityUtils.getCurrentUserId()
                .orElseThrow(() -> new AccessDeniedException("Authentication is required."));

        return postRepository.findByAuthorIdOrderByUpdatedAtDesc(currentUserId, pageable)
                .map(KnowledgePostResponseDto::fromEntity);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<KnowledgePostResponseDto> getAllPostsForAdmin(String keyword, PostCategory category, PostStatus status, Pageable pageable) {
        if (!securityUtils.hasRole("ADMIN")) {
            throw new AccessDeniedException("Only administrators can view all posts.");
        }
        Specification<KnowledgePost> spec = buildSpec(keyword, category, status);
        return postRepository.findAll(spec, pageable).map(KnowledgePostResponseDto::fromEntity);
    }

    @Override
    @Transactional
    public void deletePost(Long id) {
        KnowledgePost post = findOrThrow(id);
        verifyAuthorOrAdmin(post);
        postRepository.delete(post);
    }

    private Specification<KnowledgePost> buildSpec(String keyword, PostCategory category, PostStatus status) {
        return (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (status != null) {
                predicates.add(cb.equal(root.get("status"), status));
            }
            if (category != null) {
                predicates.add(cb.equal(root.get("category"), category));
            }
            if (keyword != null && !keyword.isBlank()) {
                String pattern = "%" + keyword.trim().toLowerCase() + "%";
                predicates.add(cb.or(
                        cb.like(cb.lower(root.get("title")), pattern),
                        cb.like(cb.lower(root.get("summary")), pattern),
                        cb.like(cb.lower(root.get("content")), pattern)
                ));
            }
            return cb.and(predicates.toArray(new Predicate[0]));
        };
    }

    private KnowledgePost findOrThrow(Long id) {
        return postRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Knowledge post not found with ID: " + id));
    }

    private void verifyAuthorOrAdmin(KnowledgePost post) {
        Long currentUserId = securityUtils.getCurrentUserId()
                .orElseThrow(() -> new AccessDeniedException("Authentication is required."));

        boolean isAdmin = securityUtils.hasRole("ADMIN");
        boolean isAuthor = post.getAuthor() != null && post.getAuthor().getId().equals(currentUserId);
        if (!isAuthor && !isAdmin) {
            throw new AccessDeniedException("You are not authorized to manage this knowledge post.");
        }
    }

    private void validateRequest(KnowledgePostRequestDto dto) {
        if (dto == null) {
            throw new BadRequestException("Post details are required.");
        }
        if (dto.getTitle() == null || dto.getTitle().isBlank()) {
            throw new BadRequestException("Post title is required.");
        }
        if (dto.getContent() == null || dto.getContent().isBlank()) {
            throw new BadRequestException("Post content is required.");
        }
        if (dto.getCategory() == null) {
            throw new BadRequestException("Post category is required.");
        }
    }

    private void applyDto(KnowledgePost post, KnowledgePostRequestDto dto) {
        post.setTitle(dto.getTitle().trim());
        post.setSummary(dto.getSummary() != null && !dto.getSummary().isBlank() ? dto.getSummary().trim() : null);
        post.setContent(dto.getContent().trim());
        post.setCategory(dto.getCategory());
    }
}

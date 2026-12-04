package com.kuet.kuet_connect.repository;

import com.kuet.kuet_connect.entity.KnowledgePost;
import com.kuet.kuet_connect.entity.enums.PostStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.stereotype.Repository;

@Repository
public interface KnowledgePostRepository extends JpaRepository<KnowledgePost, Long>, JpaSpecificationExecutor<KnowledgePost> {

    Page<KnowledgePost> findByAuthorIdOrderByUpdatedAtDesc(Long authorId, Pageable pageable);

    long countByStatus(PostStatus status);
}

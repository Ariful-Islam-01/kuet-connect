package com.kuet.kuet_connect.repository;

import com.kuet.kuet_connect.entity.Announcement;
import com.kuet.kuet_connect.entity.enums.PostStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.stereotype.Repository;

@Repository
public interface AnnouncementRepository extends JpaRepository<Announcement, Long>, JpaSpecificationExecutor<Announcement> {

    Page<Announcement> findByStatusOrderByPinnedDescPublishedAtDesc(PostStatus status, Pageable pageable);

    long countByStatus(PostStatus status);
}

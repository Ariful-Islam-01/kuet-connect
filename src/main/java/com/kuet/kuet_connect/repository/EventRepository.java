package com.kuet.kuet_connect.repository;

import com.kuet.kuet_connect.entity.Event;
import com.kuet.kuet_connect.entity.enums.EventStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.stereotype.Repository;

@Repository
public interface EventRepository extends JpaRepository<Event, Long>, JpaSpecificationExecutor<Event> {

    Page<Event> findByCreatedByIdOrderByEventDateDesc(Long userId, Pageable pageable);

    long countByStatus(EventStatus status);
}

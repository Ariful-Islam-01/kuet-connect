package com.kuet.kuet_connect.repository;

import com.kuet.kuet_connect.entity.EventRegistration;
import com.kuet.kuet_connect.entity.enums.RegistrationStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface EventRegistrationRepository extends JpaRepository<EventRegistration, Long> {

    Optional<EventRegistration> findByEventIdAndUserId(Long eventId, Long userId);

    boolean existsByEventIdAndUserIdAndStatus(Long eventId, Long userId, RegistrationStatus status);

    long countByEventIdAndStatus(Long eventId, RegistrationStatus status);

    boolean existsByEventIdAndStatus(Long eventId, RegistrationStatus status);

    Page<EventRegistration> findByEventIdAndStatusOrderByRegisteredAtDesc(Long eventId, RegistrationStatus status, Pageable pageable);

    Page<EventRegistration> findByUserIdAndStatusOrderByRegisteredAtDesc(Long userId, RegistrationStatus status, Pageable pageable);
}

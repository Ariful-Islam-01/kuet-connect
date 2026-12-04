package com.kuet.kuet_connect.service;

import com.kuet.kuet_connect.dto.EventRegistrationResponseDto;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

public interface EventRegistrationService {

    EventRegistrationResponseDto registerForEvent(Long eventId);

    EventRegistrationResponseDto cancelRegistration(Long eventId);

    boolean isUserRegistered(Long eventId);

    Page<EventRegistrationResponseDto> getMyRegistrations(Pageable pageable);

    Page<EventRegistrationResponseDto> getEventRegistrations(Long eventId, Pageable pageable);
}

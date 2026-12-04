package com.kuet.kuet_connect.service;

import com.kuet.kuet_connect.dto.EventRequestDto;
import com.kuet.kuet_connect.dto.EventResponseDto;
import com.kuet.kuet_connect.entity.enums.EventStatus;
import com.kuet.kuet_connect.entity.enums.EventType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

public interface EventService {

    EventResponseDto createEvent(EventRequestDto dto);

    EventResponseDto updateEvent(Long id, EventRequestDto dto);

    EventResponseDto getEventById(Long id);

    EventRequestDto getEventForEdit(Long id);

    Page<EventResponseDto> searchEvents(String keyword, EventType eventType, EventStatus status, Boolean upcomingOnly, Pageable pageable);

    Page<EventResponseDto> getMyCreatedEvents(Pageable pageable);

    EventResponseDto cancelEvent(Long id);

    void deleteEvent(Long id);
}

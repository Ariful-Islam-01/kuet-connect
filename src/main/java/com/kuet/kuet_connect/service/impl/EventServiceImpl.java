package com.kuet.kuet_connect.service.impl;

import com.kuet.kuet_connect.dto.EventRequestDto;
import com.kuet.kuet_connect.dto.EventResponseDto;
import com.kuet.kuet_connect.entity.Event;
import com.kuet.kuet_connect.entity.User;
import com.kuet.kuet_connect.entity.enums.EventStatus;
import com.kuet.kuet_connect.entity.enums.EventType;
import com.kuet.kuet_connect.entity.enums.RegistrationStatus;
import com.kuet.kuet_connect.exception.BadRequestException;
import com.kuet.kuet_connect.exception.ResourceNotFoundException;
import com.kuet.kuet_connect.repository.EventRegistrationRepository;
import com.kuet.kuet_connect.repository.EventRepository;
import com.kuet.kuet_connect.repository.UserRepository;
import com.kuet.kuet_connect.security.SecurityUtils;
import com.kuet.kuet_connect.service.EventService;
import jakarta.persistence.criteria.Predicate;
import org.springframework.dao.DataIntegrityViolationException;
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
public class EventServiceImpl implements EventService {

    private final EventRepository eventRepository;
    private final EventRegistrationRepository registrationRepository;
    private final UserRepository userRepository;
    private final SecurityUtils securityUtils;

    public EventServiceImpl(EventRepository eventRepository,
                            EventRegistrationRepository registrationRepository,
                            UserRepository userRepository,
                            SecurityUtils securityUtils) {
        this.eventRepository = eventRepository;
        this.registrationRepository = registrationRepository;
        this.userRepository = userRepository;
        this.securityUtils = securityUtils;
    }

    @Override
    @Transactional
    public EventResponseDto createEvent(EventRequestDto dto) {
        Long currentUserId = securityUtils.getCurrentUserId()
                .orElseThrow(() -> new AccessDeniedException("Authentication is required to create an event."));

        boolean isAdmin = securityUtils.hasRole("ADMIN");
        boolean isVerifiedAlumni = securityUtils.hasRole("ALUMNI") && securityUtils.isCurrentAlumniVerified();
        if (!isAdmin && !isVerifiedAlumni) {
            throw new AccessDeniedException("Only verified alumni or administrators can create events.");
        }

        validateEventRequest(dto);

        User creator = userRepository.findById(currentUserId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found with ID: " + currentUserId));

        Event event = new Event();
        applyDtoToEvent(event, dto);
        event.setStatus(EventStatus.UPCOMING);
        event.setCreatedBy(creator);

        Event saved = eventRepository.save(event);
        return EventResponseDto.fromEntity(saved, 0L);
    }

    @Override
    @Transactional
    public EventResponseDto updateEvent(Long id, EventRequestDto dto) {
        Event event = findEventOrThrow(id);
        verifyOwnerOrAdmin(event);
        validateEventRequest(dto);

        long activeRegistrations = registrationRepository.countByEventIdAndStatus(id, RegistrationStatus.REGISTERED);
        if (dto.getMaxCapacity() < activeRegistrations) {
            throw new BadRequestException(
                    "Maximum capacity (" + dto.getMaxCapacity() + ") cannot be less than current registrations (" + activeRegistrations + ").");
        }

        applyDtoToEvent(event, dto);
        Event updated = eventRepository.save(event);
        return EventResponseDto.fromEntity(updated, activeRegistrations);
    }

    @Override
    @Transactional(readOnly = true)
    public EventResponseDto getEventById(Long id) {
        Event event = findEventOrThrow(id);
        long registeredCount = registrationRepository.countByEventIdAndStatus(id, RegistrationStatus.REGISTERED);
        return EventResponseDto.fromEntity(event, registeredCount);
    }

    @Override
    @Transactional(readOnly = true)
    public EventRequestDto getEventForEdit(Long id) {
        Event event = findEventOrThrow(id);
        verifyOwnerOrAdmin(event);

        EventRequestDto dto = new EventRequestDto();
        dto.setTitle(event.getTitle());
        dto.setDescription(event.getDescription());
        dto.setEventType(event.getEventType());
        dto.setLocation(event.getLocation());
        dto.setEventDate(event.getEventDate());
        dto.setRegistrationDeadline(event.getRegistrationDeadline());
        dto.setMaxCapacity(event.getMaxCapacity());
        return dto;
    }

    @Override
    @Transactional(readOnly = true)
    public Page<EventResponseDto> searchEvents(String keyword, EventType eventType, EventStatus status, Boolean upcomingOnly, Pageable pageable) {
        Specification<Event> spec = (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();

            if (keyword != null && !keyword.isBlank()) {
                String pattern = "%" + keyword.trim().toLowerCase() + "%";
                predicates.add(cb.or(
                        cb.like(cb.lower(root.get("title")), pattern),
                        cb.like(cb.lower(root.get("description")), pattern),
                        cb.like(cb.lower(root.get("location")), pattern)
                ));
            }
            if (eventType != null) {
                predicates.add(cb.equal(root.get("eventType"), eventType));
            }
            if (status != null) {
                predicates.add(cb.equal(root.get("status"), status));
            } else if (Boolean.TRUE.equals(upcomingOnly)) {
                predicates.add(cb.equal(root.get("status"), EventStatus.UPCOMING));
                predicates.add(cb.greaterThanOrEqualTo(root.get("eventDate"), LocalDateTime.now()));
            }

            return cb.and(predicates.toArray(new Predicate[0]));
        };

        return eventRepository.findAll(spec, pageable).map(event -> {
            long count = registrationRepository.countByEventIdAndStatus(event.getId(), RegistrationStatus.REGISTERED);
            return EventResponseDto.fromEntity(event, count);
        });
    }

    @Override
    @Transactional(readOnly = true)
    public Page<EventResponseDto> getMyCreatedEvents(Pageable pageable) {
        Long currentUserId = securityUtils.getCurrentUserId()
                .orElseThrow(() -> new AccessDeniedException("Authentication is required."));

        return eventRepository.findByCreatedByIdOrderByEventDateDesc(currentUserId, pageable)
                .map(event -> {
                    long count = registrationRepository.countByEventIdAndStatus(event.getId(), RegistrationStatus.REGISTERED);
                    return EventResponseDto.fromEntity(event, count);
                });
    }

    @Override
    @Transactional
    public EventResponseDto cancelEvent(Long id) {
        Event event = findEventOrThrow(id);
        verifyOwnerOrAdmin(event);

        event.setStatus(EventStatus.CANCELLED);
        Event saved = eventRepository.save(event);
        long count = registrationRepository.countByEventIdAndStatus(id, RegistrationStatus.REGISTERED);
        return EventResponseDto.fromEntity(saved, count);
    }

    @Override
    @Transactional
    public void deleteEvent(Long id) {
        Event event = findEventOrThrow(id);
        verifyOwnerOrAdmin(event);

        if (registrationRepository.existsByEventIdAndStatus(id, RegistrationStatus.REGISTERED)) {
            throw new BadRequestException("Cannot delete an event with active registrations. Cancel the event instead.");
        }

        try {
            eventRepository.delete(event);
            eventRepository.flush();
        } catch (DataIntegrityViolationException ex) {
            throw new BadRequestException("Cannot delete an event that has registration records. Cancel the event instead.");
        }
    }

    private Event findEventOrThrow(Long id) {
        return eventRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Event not found with ID: " + id));
    }

    private void verifyOwnerOrAdmin(Event event) {
        Long currentUserId = securityUtils.getCurrentUserId()
                .orElseThrow(() -> new AccessDeniedException("Authentication is required."));

        boolean isAdmin = securityUtils.hasRole("ADMIN");
        boolean isOwner = event.getCreatedBy() != null && event.getCreatedBy().getId().equals(currentUserId);

        if (!isOwner && !isAdmin) {
            throw new AccessDeniedException("You are not authorized to manage this event.");
        }
    }

    private void validateEventRequest(EventRequestDto dto) {
        if (dto == null) {
            throw new BadRequestException("Event details are required.");
        }
        if (dto.getTitle() == null || dto.getTitle().isBlank()) {
            throw new BadRequestException("Event title is required.");
        }
        if (dto.getDescription() == null || dto.getDescription().isBlank()) {
            throw new BadRequestException("Event description is required.");
        }
        if (dto.getEventType() == null) {
            throw new BadRequestException("Event type is required.");
        }
        if (dto.getLocation() == null || dto.getLocation().isBlank()) {
            throw new BadRequestException("Event location is required.");
        }
        if (dto.getEventDate() == null) {
            throw new BadRequestException("Event date and time is required.");
        }
        if (dto.getRegistrationDeadline() == null) {
            throw new BadRequestException("Registration deadline is required.");
        }
        if (dto.getMaxCapacity() == null || dto.getMaxCapacity() < 1) {
            throw new BadRequestException("Maximum capacity must be at least 1.");
        }

        LocalDateTime now = LocalDateTime.now();
        if (dto.getEventDate().isBefore(now)) {
            throw new BadRequestException("Event date cannot be in the past.");
        }
        if (dto.getRegistrationDeadline().isBefore(now)) {
            throw new BadRequestException("Registration deadline cannot be in the past.");
        }
        if (dto.getRegistrationDeadline().isAfter(dto.getEventDate())) {
            throw new BadRequestException("Registration deadline cannot be after the event date.");
        }
    }

    private void applyDtoToEvent(Event event, EventRequestDto dto) {
        event.setTitle(dto.getTitle().trim());
        event.setDescription(dto.getDescription().trim());
        event.setEventType(dto.getEventType());
        event.setLocation(dto.getLocation().trim());
        event.setEventDate(dto.getEventDate());
        event.setRegistrationDeadline(dto.getRegistrationDeadline());
        event.setMaxCapacity(dto.getMaxCapacity());
    }
}

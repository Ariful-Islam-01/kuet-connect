package com.kuet.kuet_connect.service.impl;

import com.kuet.kuet_connect.dto.EventRegistrationResponseDto;
import com.kuet.kuet_connect.entity.Event;
import com.kuet.kuet_connect.entity.EventRegistration;
import com.kuet.kuet_connect.entity.User;
import com.kuet.kuet_connect.entity.enums.EventStatus;
import com.kuet.kuet_connect.entity.enums.RegistrationStatus;
import com.kuet.kuet_connect.event.EventRegistrationEvent;
import com.kuet.kuet_connect.exception.BadRequestException;
import com.kuet.kuet_connect.exception.ResourceNotFoundException;
import com.kuet.kuet_connect.repository.EventRegistrationRepository;
import com.kuet.kuet_connect.repository.EventRepository;
import com.kuet.kuet_connect.repository.UserRepository;
import com.kuet.kuet_connect.security.SecurityUtils;
import com.kuet.kuet_connect.service.EventRegistrationService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Optional;

@Service
public class EventRegistrationServiceImpl implements EventRegistrationService {

    private final EventRegistrationRepository registrationRepository;
    private final EventRepository eventRepository;
    private final UserRepository userRepository;
    private final SecurityUtils securityUtils;
    private ApplicationEventPublisher eventPublisher;

    public EventRegistrationServiceImpl(EventRegistrationRepository registrationRepository,
                                        EventRepository eventRepository,
                                        UserRepository userRepository,
                                        SecurityUtils securityUtils) {
        this.registrationRepository = registrationRepository;
        this.eventRepository = eventRepository;
        this.userRepository = userRepository;
        this.securityUtils = securityUtils;
    }

    @Autowired(required = false)
    public void setEventPublisher(ApplicationEventPublisher eventPublisher) {
        this.eventPublisher = eventPublisher;
    }

    @Override
    @Transactional
    public EventRegistrationResponseDto registerForEvent(Long eventId) {
        Long userId = securityUtils.getCurrentUserId()
                .orElseThrow(() -> new AccessDeniedException("Authentication is required to register for an event."));

        Event event = eventRepository.findById(eventId)
                .orElseThrow(() -> new ResourceNotFoundException("Event not found with ID: " + eventId));

        if (event.getStatus() != EventStatus.UPCOMING) {
            throw new BadRequestException("Registration is only open for upcoming events.");
        }

        LocalDateTime now = LocalDateTime.now();
        if (event.getRegistrationDeadline() != null && now.isAfter(event.getRegistrationDeadline())) {
            throw new BadRequestException("The registration deadline for this event has passed.");
        }

        if (event.getEventDate() != null && now.isAfter(event.getEventDate())) {
            throw new BadRequestException("This event has already started or passed.");
        }

        Optional<EventRegistration> existingOpt = registrationRepository.findByEventIdAndUserId(eventId, userId);
        if (existingOpt.isPresent() && existingOpt.get().getStatus() == RegistrationStatus.REGISTERED) {
            throw new BadRequestException("You are already registered for this event.");
        }

        long currentCount = registrationRepository.countByEventIdAndStatus(eventId, RegistrationStatus.REGISTERED);
        if (event.getMaxCapacity() != null && currentCount >= event.getMaxCapacity()) {
            throw new BadRequestException("This event has reached its maximum capacity.");
        }

        EventRegistration registration;
        if (existingOpt.isPresent()) {
            registration = existingOpt.get();
            registration.setStatus(RegistrationStatus.REGISTERED);
        } else {
            User user = userRepository.findById(userId)
                    .orElseThrow(() -> new ResourceNotFoundException("User not found with ID: " + userId));
            registration = new EventRegistration();
            registration.setEvent(event);
            registration.setUser(user);
            registration.setStatus(RegistrationStatus.REGISTERED);
        }

        EventRegistration saved = registrationRepository.save(registration);
        if (eventPublisher != null) {
            eventPublisher.publishEvent(new EventRegistrationEvent(
                    saved.getEvent(), saved.getUser(), RegistrationStatus.REGISTERED));
        }
        return EventRegistrationResponseDto.fromEntity(saved);
    }

    @Override
    @Transactional
    public EventRegistrationResponseDto cancelRegistration(Long eventId) {
        Long userId = securityUtils.getCurrentUserId()
                .orElseThrow(() -> new AccessDeniedException("Authentication is required."));

        EventRegistration registration = registrationRepository.findByEventIdAndUserId(eventId, userId)
                .orElseThrow(() -> new ResourceNotFoundException("No registration found for this event."));

        if (registration.getStatus() == RegistrationStatus.CANCELLED) {
            throw new BadRequestException("Your registration for this event is already cancelled.");
        }

        Event event = registration.getEvent();
        if (event != null && event.getEventDate() != null && LocalDateTime.now().isAfter(event.getEventDate())) {
            throw new BadRequestException("Cannot cancel registration after the event has already occurred.");
        }

        registration.setStatus(RegistrationStatus.CANCELLED);
        EventRegistration saved = registrationRepository.save(registration);
        if (eventPublisher != null) {
            eventPublisher.publishEvent(new EventRegistrationEvent(
                    saved.getEvent(), saved.getUser(), RegistrationStatus.CANCELLED));
        }
        return EventRegistrationResponseDto.fromEntity(saved);
    }

    @Override
    @Transactional(readOnly = true)
    public boolean isUserRegistered(Long eventId) {
        return securityUtils.getCurrentUserId()
                .map(userId -> registrationRepository.existsByEventIdAndUserIdAndStatus(eventId, userId, RegistrationStatus.REGISTERED))
                .orElse(false);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<EventRegistrationResponseDto> getMyRegistrations(Pageable pageable) {
        Long userId = securityUtils.getCurrentUserId()
                .orElseThrow(() -> new AccessDeniedException("Authentication is required."));

        return registrationRepository.findByUserIdAndStatusOrderByRegisteredAtDesc(userId, RegistrationStatus.REGISTERED, pageable)
                .map(EventRegistrationResponseDto::fromEntity);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<EventRegistrationResponseDto> getEventRegistrations(Long eventId, Pageable pageable) {
        Event event = eventRepository.findById(eventId)
                .orElseThrow(() -> new ResourceNotFoundException("Event not found with ID: " + eventId));

        Long currentUserId = securityUtils.getCurrentUserId()
                .orElseThrow(() -> new AccessDeniedException("Authentication is required."));

        boolean isAdmin = securityUtils.hasRole("ADMIN");
        boolean isOwner = event.getCreatedBy() != null && event.getCreatedBy().getId().equals(currentUserId);
        if (!isOwner && !isAdmin) {
            throw new AccessDeniedException("You are not authorized to view registrations for this event.");
        }

        return registrationRepository.findByEventIdAndStatusOrderByRegisteredAtDesc(eventId, RegistrationStatus.REGISTERED, pageable)
                .map(EventRegistrationResponseDto::fromEntity);
    }
}

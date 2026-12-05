package com.kuet.kuet_connect.unit;

import com.kuet.kuet_connect.dto.EventRequestDto;
import com.kuet.kuet_connect.dto.EventResponseDto;
import com.kuet.kuet_connect.entity.Event;
import com.kuet.kuet_connect.entity.User;
import com.kuet.kuet_connect.entity.enums.EventStatus;
import com.kuet.kuet_connect.entity.enums.EventType;
import com.kuet.kuet_connect.entity.enums.RegistrationStatus;
import com.kuet.kuet_connect.exception.BadRequestException;
import com.kuet.kuet_connect.repository.EventRegistrationRepository;
import com.kuet.kuet_connect.repository.EventRepository;
import com.kuet.kuet_connect.repository.UserRepository;
import com.kuet.kuet_connect.security.SecurityUtils;
import com.kuet.kuet_connect.service.impl.EventServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.access.AccessDeniedException;

import java.time.LocalDateTime;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class EventServiceTest {

    @Mock
    private EventRepository eventRepository;

    @Mock
    private EventRegistrationRepository registrationRepository;

    @Mock
    private UserRepository userRepository;

    @Mock
    private SecurityUtils securityUtils;

    @InjectMocks
    private EventServiceImpl eventService;

    private User verifiedAlumni;
    private EventRequestDto validRequest;

    @BeforeEach
    void setUp() {
        verifiedAlumni = new User();
        verifiedAlumni.setId(10L);
        verifiedAlumni.setFullName("Tanvir Ahmed");
        verifiedAlumni.setDepartment("CSE");

        validRequest = new EventRequestDto();
        validRequest.setTitle("AI & Distributed Systems Seminar");
        validRequest.setDescription("Deep dive into scalable systems.");
        validRequest.setEventType(EventType.SEMINAR);
        validRequest.setLocation("KUET Auditorium");
        validRequest.setEventDate(LocalDateTime.now().plusDays(10));
        validRequest.setRegistrationDeadline(LocalDateTime.now().plusDays(5));
        validRequest.setMaxCapacity(100);
    }

    @Test
    @DisplayName("Verified alumni can create an upcoming event")
    void createEvent_verifiedAlumni_succeeds() {
        when(securityUtils.getCurrentUserId()).thenReturn(Optional.of(10L));
        when(securityUtils.hasRole("ADMIN")).thenReturn(false);
        when(securityUtils.hasRole("ALUMNI")).thenReturn(true);
        when(securityUtils.isCurrentAlumniVerified()).thenReturn(true);
        when(userRepository.findById(10L)).thenReturn(Optional.of(verifiedAlumni));
        when(eventRepository.save(any(Event.class))).thenAnswer(inv -> {
            Event ev = inv.getArgument(0);
            ev.setId(1L);
            return ev;
        });

        EventResponseDto result = eventService.createEvent(validRequest);

        assertNotNull(result);
        assertEquals(1L, result.getId());
        assertEquals(EventStatus.UPCOMING, result.getStatus());
        assertEquals(100, result.getMaxCapacity());
        assertEquals(100, result.getAvailableSeats());
    }

    @Test
    @DisplayName("Unverified alumni cannot create an event")
    void createEvent_unverifiedAlumni_throwsAccessDenied() {
        when(securityUtils.getCurrentUserId()).thenReturn(Optional.of(10L));
        when(securityUtils.hasRole("ADMIN")).thenReturn(false);
        when(securityUtils.hasRole("ALUMNI")).thenReturn(true);
        when(securityUtils.isCurrentAlumniVerified()).thenReturn(false);

        assertThrows(AccessDeniedException.class, () -> eventService.createEvent(validRequest));
        verify(eventRepository, never()).save(any());
    }

    @Test
    @DisplayName("Registration deadline after event date is rejected")
    void createEvent_deadlineAfterEventDate_throwsBadRequest() {
        when(securityUtils.getCurrentUserId()).thenReturn(Optional.of(10L));
        when(securityUtils.hasRole("ADMIN")).thenReturn(true);

        validRequest.setRegistrationDeadline(validRequest.getEventDate().plusDays(1));

        assertThrows(BadRequestException.class, () -> eventService.createEvent(validRequest));
    }

    @Test
    @DisplayName("Update rejects capacity smaller than current active registrations")
    void updateEvent_capacityBelowRegistrations_throwsBadRequest() {
        Event existing = new Event();
        existing.setId(5L);
        existing.setCreatedBy(verifiedAlumni);

        when(eventRepository.findById(5L)).thenReturn(Optional.of(existing));
        when(securityUtils.getCurrentUserId()).thenReturn(Optional.of(10L));
        when(securityUtils.hasRole("ADMIN")).thenReturn(false);
        when(registrationRepository.countByEventIdAndStatus(5L, RegistrationStatus.REGISTERED)).thenReturn(30L);

        validRequest.setMaxCapacity(20);

        assertThrows(BadRequestException.class, () -> eventService.updateEvent(5L, validRequest));
        verify(eventRepository, never()).save(any());
    }

    @Test
    @DisplayName("Delete fails when event has active registrations")
    void deleteEvent_withActiveRegistrations_throwsBadRequest() {
        Event existing = new Event();
        existing.setId(5L);
        existing.setCreatedBy(verifiedAlumni);

        when(eventRepository.findById(5L)).thenReturn(Optional.of(existing));
        when(securityUtils.getCurrentUserId()).thenReturn(Optional.of(10L));
        when(securityUtils.hasRole("ADMIN")).thenReturn(false);
        when(registrationRepository.existsByEventIdAndStatus(5L, RegistrationStatus.REGISTERED)).thenReturn(true);

        assertThrows(BadRequestException.class, () -> eventService.deleteEvent(5L));
        verify(eventRepository, never()).delete(any(Event.class));
    }
}

package com.kuet.kuet_connect.unit;

import com.kuet.kuet_connect.dto.EventRegistrationResponseDto;
import com.kuet.kuet_connect.entity.Event;
import com.kuet.kuet_connect.entity.EventRegistration;
import com.kuet.kuet_connect.entity.User;
import com.kuet.kuet_connect.entity.enums.EventStatus;
import com.kuet.kuet_connect.entity.enums.RegistrationStatus;
import com.kuet.kuet_connect.exception.BadRequestException;
import com.kuet.kuet_connect.repository.EventRegistrationRepository;
import com.kuet.kuet_connect.repository.EventRepository;
import com.kuet.kuet_connect.repository.UserRepository;
import com.kuet.kuet_connect.security.SecurityUtils;
import com.kuet.kuet_connect.service.impl.EventRegistrationServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class EventRegistrationServiceTest {

    @Mock
    private EventRegistrationRepository registrationRepository;

    @Mock
    private EventRepository eventRepository;

    @Mock
    private UserRepository userRepository;

    @Mock
    private SecurityUtils securityUtils;

    @InjectMocks
    private EventRegistrationServiceImpl registrationService;

    private Event upcomingEvent;
    private User student;

    @BeforeEach
    void setUp() {
        student = new User();
        student.setId(20L);
        student.setFullName("Rahim Uddin");
        student.setEmail("rahim@kuet.ac.bd");
        student.setDepartment("CSE");

        upcomingEvent = new Event();
        upcomingEvent.setId(100L);
        upcomingEvent.setTitle("Career Fair 2026");
        upcomingEvent.setStatus(EventStatus.UPCOMING);
        upcomingEvent.setMaxCapacity(2);
        upcomingEvent.setEventDate(LocalDateTime.now().plusDays(10));
        upcomingEvent.setRegistrationDeadline(LocalDateTime.now().plusDays(5));
    }

    @Test
    @DisplayName("User can register when event has capacity and deadline has not passed")
    void registerForEvent_valid_succeeds() {
        when(securityUtils.getCurrentUserId()).thenReturn(Optional.of(20L));
        when(eventRepository.findById(100L)).thenReturn(Optional.of(upcomingEvent));
        when(registrationRepository.findByEventIdAndUserId(100L, 20L)).thenReturn(Optional.empty());
        when(registrationRepository.countByEventIdAndStatus(100L, RegistrationStatus.REGISTERED)).thenReturn(1L);
        when(userRepository.findById(20L)).thenReturn(Optional.of(student));
        when(registrationRepository.save(any(EventRegistration.class))).thenAnswer(inv -> {
            EventRegistration reg = inv.getArgument(0);
            reg.setId(1L);
            return reg;
        });

        EventRegistrationResponseDto result = registrationService.registerForEvent(100L);

        assertEquals(RegistrationStatus.REGISTERED, result.getStatus());
        assertEquals(100L, result.getEventId());
        assertEquals(20L, result.getUserId());
    }

    @Test
    @DisplayName("Registration rejected when event capacity is full")
    void registerForEvent_fullCapacity_throwsBadRequest() {
        when(securityUtils.getCurrentUserId()).thenReturn(Optional.of(20L));
        when(eventRepository.findById(100L)).thenReturn(Optional.of(upcomingEvent));
        when(registrationRepository.findByEventIdAndUserId(100L, 20L)).thenReturn(Optional.empty());
        when(registrationRepository.countByEventIdAndStatus(100L, RegistrationStatus.REGISTERED)).thenReturn(2L);

        assertThrows(BadRequestException.class, () -> registrationService.registerForEvent(100L));
        verify(registrationRepository, never()).save(any());
    }

    @Test
    @DisplayName("Registration rejected when registration deadline has passed")
    void registerForEvent_deadlinePassed_throwsBadRequest() {
        upcomingEvent.setRegistrationDeadline(LocalDateTime.now().minusMinutes(1));

        when(securityUtils.getCurrentUserId()).thenReturn(Optional.of(20L));
        when(eventRepository.findById(100L)).thenReturn(Optional.of(upcomingEvent));

        assertThrows(BadRequestException.class, () -> registrationService.registerForEvent(100L));
        verify(registrationRepository, never()).save(any());
    }

    @Test
    @DisplayName("Duplicate active registration is rejected")
    void registerForEvent_duplicate_throwsBadRequest() {
        EventRegistration existing = new EventRegistration();
        existing.setStatus(RegistrationStatus.REGISTERED);

        when(securityUtils.getCurrentUserId()).thenReturn(Optional.of(20L));
        when(eventRepository.findById(100L)).thenReturn(Optional.of(upcomingEvent));
        when(registrationRepository.findByEventIdAndUserId(100L, 20L)).thenReturn(Optional.of(existing));

        assertThrows(BadRequestException.class, () -> registrationService.registerForEvent(100L));
    }

    @Test
    @DisplayName("User can cancel an active registration")
    void cancelRegistration_valid_setsCancelled() {
        EventRegistration existing = new EventRegistration();
        existing.setId(5L);
        existing.setEvent(upcomingEvent);
        existing.setUser(student);
        existing.setStatus(RegistrationStatus.REGISTERED);

        when(securityUtils.getCurrentUserId()).thenReturn(Optional.of(20L));
        when(registrationRepository.findByEventIdAndUserId(100L, 20L)).thenReturn(Optional.of(existing));
        when(registrationRepository.save(any(EventRegistration.class))).thenAnswer(inv -> inv.getArgument(0));

        EventRegistrationResponseDto result = registrationService.cancelRegistration(100L);

        assertEquals(RegistrationStatus.CANCELLED, result.getStatus());
    }
}

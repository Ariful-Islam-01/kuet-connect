package com.kuet.kuet_connect.unit;

import com.kuet.kuet_connect.entity.Event;
import com.kuet.kuet_connect.entity.Job;
import com.kuet.kuet_connect.entity.Notification;
import com.kuet.kuet_connect.entity.User;
import com.kuet.kuet_connect.entity.enums.ApplicationStatus;
import com.kuet.kuet_connect.entity.enums.NotificationType;
import com.kuet.kuet_connect.entity.enums.RegistrationStatus;
import com.kuet.kuet_connect.entity.enums.VerificationStatus;
import com.kuet.kuet_connect.event.AlumniVerificationStatusChangedEvent;
import com.kuet.kuet_connect.event.EventRegistrationEvent;
import com.kuet.kuet_connect.event.JobApplicationStatusChangedEvent;
import com.kuet.kuet_connect.event.JobApplicationSubmittedEvent;
import com.kuet.kuet_connect.repository.NotificationRepository;
import com.kuet.kuet_connect.security.SecurityUtils;
import com.kuet.kuet_connect.service.impl.NotificationServiceImpl;
import com.kuet.kuet_connect.service.notification.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.security.access.AccessDeniedException;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class NotificationPatternAndServiceTest {

    @Mock
    private NotificationRepository notificationRepository;

    @Mock
    private SecurityUtils securityUtils;

    @Mock
    private ObjectProvider<JavaMailSender> mailSenderProvider;

    @Mock
    private JavaMailSender javaMailSender;

    private NotificationFactory factory;
    private User alumni;
    private User student;

    @BeforeEach
    void setUp() {
        factory = new NotificationFactory();

        alumni = new User();
        alumni.setId(1L);
        alumni.setFullName("Tanvir Ahmed");
        alumni.setEmail("alumni@kuet.ac.bd");
        alumni.setDepartment("CSE");

        student = new User();
        student.setId(2L);
        student.setFullName("Sadman Sakib");
        student.setEmail("student@kuet.ac.bd");
        student.setDepartment("CSE");
    }

    @Test
    @DisplayName("Factory creates typed notifications for verification, job, and event triggers")
    void factoryCreatesExpectedNotifications() {
        Notification verif = factory.createAlumniVerificationNotification(alumni, VerificationStatus.APPROVED, null);
        assertEquals(NotificationType.ALUMNI_VERIFICATION_APPROVED, verif.getType());
        assertEquals("/alumni/verify", verif.getReferenceUrl());

        Job job = new Job();
        job.setId(55L);
        job.setTitle("Backend Engineer");
        job.setCompanyName("TechCo");
        job.setPostedBy(alumni);

        Notification jobApp = factory.createJobApplicationReceivedNotification(job, student);
        assertEquals(NotificationType.JOB_APPLICATION_RECEIVED, jobApp.getType());
        assertEquals(alumni, jobApp.getRecipient());

        Event event = new Event();
        event.setId(77L);
        event.setTitle("Tech Talk");
        event.setLocation("KUET Auditorium");

        Notification evReg = factory.createEventRegistrationNotification(event, student, RegistrationStatus.REGISTERED);
        assertEquals(NotificationType.EVENT_REGISTRATION_CONFIRMED, evReg.getType());
        assertEquals("/events/77", evReg.getReferenceUrl());
    }

    @Test
    @DisplayName("Bridge & Adapter: MultiChannelNotificationDispatcher delivers to DB and Email when enabled")
    void bridgeAndAdapter_dispatchToDbAndEmail() {
        when(mailSenderProvider.getIfAvailable()).thenReturn(javaMailSender);
        SpringMailSenderAdapter emailAdapter = new SpringMailSenderAdapter(mailSenderProvider, true, "noreply@kuet.ac.bd");

        NotificationChannel dbChannel = new DatabaseNotificationChannel(notificationRepository);
        NotificationChannel emailChannel = new EmailNotificationChannel(emailAdapter);
        NotificationDispatcher dispatcher = new MultiChannelNotificationDispatcher(List.of(dbChannel, emailChannel));

        Notification notification = factory.createAlumniVerificationNotification(alumni, VerificationStatus.APPROVED, null);
        dispatcher.dispatch(notification);

        verify(notificationRepository, times(1)).save(notification);
        verify(javaMailSender, times(1)).send(any(SimpleMailMessage.class));
    }

    @Test
    @DisplayName("Adapter safely skips SMTP when email is disabled")
    void emailAdapter_disabled_skipsMailSender() {
        when(mailSenderProvider.getIfAvailable()).thenReturn(javaMailSender);
        SpringMailSenderAdapter emailAdapter = new SpringMailSenderAdapter(mailSenderProvider, false, "noreply@kuet.ac.bd");

        emailAdapter.sendEmail("user@kuet.ac.bd", "Test", "Body");

        verify(javaMailSender, never()).send(any(SimpleMailMessage.class));
    }

    @Test
    @DisplayName("Observer: NotificationEventListener handles all domain events")
    void observerListener_handlesAllDomainEvents() {
        NotificationChannel dbChannel = new DatabaseNotificationChannel(notificationRepository);
        NotificationDispatcher dispatcher = new MultiChannelNotificationDispatcher(List.of(dbChannel));
        NotificationEventListener listener = new NotificationEventListener(factory, dispatcher);

        Job job = new Job();
        job.setId(10L);
        job.setTitle("Software Engineer");
        job.setCompanyName("Acme");
        job.setPostedBy(alumni);

        Event event = new Event();
        event.setId(20L);
        event.setTitle("Alumni Meetup");
        event.setLocation("Dhaka");

        listener.onAlumniVerificationChanged(new AlumniVerificationStatusChangedEvent(alumni, VerificationStatus.REJECTED, "Blurry ID"));
        listener.onJobApplicationSubmitted(new JobApplicationSubmittedEvent(job, student));
        listener.onJobApplicationStatusChanged(new JobApplicationStatusChangedEvent(job, student, ApplicationStatus.SHORTLISTED));
        listener.onEventRegistrationChanged(new EventRegistrationEvent(event, student, RegistrationStatus.REGISTERED));

        verify(notificationRepository, times(4)).save(any(Notification.class));
    }

    @Test
    @DisplayName("NotificationService marks own notification read and blocks other users")
    void notificationService_markAsRead_enforcesOwnership() {
        NotificationServiceImpl service = new NotificationServiceImpl(notificationRepository, securityUtils);

        Notification n = new Notification();
        n.setId(99L);
        n.setRecipient(student);
        n.setRead(false);

        when(securityUtils.getCurrentUserId()).thenReturn(Optional.of(1L));
        when(notificationRepository.findById(99L)).thenReturn(Optional.of(n));
        assertThrows(AccessDeniedException.class, () -> service.markAsRead(99L));

        when(securityUtils.getCurrentUserId()).thenReturn(Optional.of(2L));
        service.markAsRead(99L);
        assertTrue(n.isRead());
        verify(notificationRepository).save(n);
    }
}

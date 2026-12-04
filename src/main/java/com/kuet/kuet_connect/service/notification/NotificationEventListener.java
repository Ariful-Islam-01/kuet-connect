package com.kuet.kuet_connect.service.notification;

import com.kuet.kuet_connect.entity.Notification;
import com.kuet.kuet_connect.event.AlumniVerificationStatusChangedEvent;
import com.kuet.kuet_connect.event.EventRegistrationEvent;
import com.kuet.kuet_connect.event.JobApplicationStatusChangedEvent;
import com.kuet.kuet_connect.event.JobApplicationSubmittedEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

/**
 * Observer pattern: reacts to domain events from Member 1, Member 2, and Member 3 modules
 * without coupling those services to notification delivery.
 */
@Component
public class NotificationEventListener {

    private final NotificationFactory notificationFactory;
    private final NotificationDispatcher notificationDispatcher;

    public NotificationEventListener(NotificationFactory notificationFactory,
                                     NotificationDispatcher notificationDispatcher) {
        this.notificationFactory = notificationFactory;
        this.notificationDispatcher = notificationDispatcher;
    }

    @EventListener
    public void onAlumniVerificationChanged(AlumniVerificationStatusChangedEvent event) {
        if (event.alumniUser() == null) {
            return;
        }
        Notification notification = notificationFactory.createAlumniVerificationNotification(
                event.alumniUser(), event.status(), event.rejectionReason());
        notificationDispatcher.dispatch(notification);
    }

    @EventListener
    public void onJobApplicationSubmitted(JobApplicationSubmittedEvent event) {
        if (event.job() == null || event.job().getPostedBy() == null || event.applicant() == null) {
            return;
        }
        Notification notification = notificationFactory.createJobApplicationReceivedNotification(
                event.job(), event.applicant());
        notificationDispatcher.dispatch(notification);
    }

    @EventListener
    public void onJobApplicationStatusChanged(JobApplicationStatusChangedEvent event) {
        if (event.job() == null || event.student() == null || event.newStatus() == null) {
            return;
        }
        Notification notification = notificationFactory.createJobApplicationStatusNotification(
                event.job(), event.student(), event.newStatus());
        notificationDispatcher.dispatch(notification);
    }

    @EventListener
    public void onEventRegistrationChanged(EventRegistrationEvent event) {
        if (event.event() == null || event.attendee() == null || event.registrationStatus() == null) {
            return;
        }
        Notification notification = notificationFactory.createEventRegistrationNotification(
                event.event(), event.attendee(), event.registrationStatus());
        notificationDispatcher.dispatch(notification);
    }
}

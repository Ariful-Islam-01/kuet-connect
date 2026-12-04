package com.kuet.kuet_connect.service.notification;

import com.kuet.kuet_connect.entity.Notification;
import org.springframework.stereotype.Component;

/**
 * Concrete Bridge Implementor: delivers notifications via EmailPort.
 */
@Component
public class EmailNotificationChannel implements NotificationChannel {

    private final EmailPort emailPort;

    public EmailNotificationChannel(EmailPort emailPort) {
        this.emailPort = emailPort;
    }

    @Override
    public void deliver(Notification notification) {
        if (notification == null || notification.getRecipient() == null) {
            return;
        }
        String email = notification.getRecipient().getEmail();
        if (email != null && !email.isBlank()) {
            emailPort.sendEmail(email, notification.getTitle(), notification.getMessage());
        }
    }
}

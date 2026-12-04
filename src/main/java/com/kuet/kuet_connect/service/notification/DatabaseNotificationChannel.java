package com.kuet.kuet_connect.service.notification;

import com.kuet.kuet_connect.entity.Notification;
import com.kuet.kuet_connect.repository.NotificationRepository;
import org.springframework.stereotype.Component;

/**
 * Concrete Bridge Implementor: persists notifications in PostgreSQL.
 */
@Component
public class DatabaseNotificationChannel implements NotificationChannel {

    private final NotificationRepository notificationRepository;

    public DatabaseNotificationChannel(NotificationRepository notificationRepository) {
        this.notificationRepository = notificationRepository;
    }

    @Override
    public void deliver(Notification notification) {
        if (notification != null && notification.getRecipient() != null) {
            notificationRepository.save(notification);
        }
    }
}

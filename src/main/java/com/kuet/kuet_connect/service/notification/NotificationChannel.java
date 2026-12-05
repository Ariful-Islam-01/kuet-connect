package com.kuet.kuet_connect.service.notification;

import com.kuet.kuet_connect.entity.Notification;

/**
 * Implementor interface in the Bridge pattern representing a delivery channel.
 */
public interface NotificationChannel {

    void deliver(Notification notification);
}

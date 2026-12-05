package com.kuet.kuet_connect.service.notification;

import com.kuet.kuet_connect.entity.Notification;

import java.util.List;

/**
 * Abstraction in the Bridge pattern decoupling notification dispatch policy from delivery channels.
 */
public abstract class NotificationDispatcher {

    protected final List<NotificationChannel> channels;

    protected NotificationDispatcher(List<NotificationChannel> channels) {
        this.channels = channels;
    }

    public abstract void dispatch(Notification notification);
}

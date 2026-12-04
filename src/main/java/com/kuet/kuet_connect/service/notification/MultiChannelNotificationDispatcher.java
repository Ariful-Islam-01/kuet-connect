package com.kuet.kuet_connect.service.notification;

import com.kuet.kuet_connect.entity.Notification;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * Refined Abstraction in the Bridge pattern that dispatches notifications across all registered channels.
 */
@Component
public class MultiChannelNotificationDispatcher extends NotificationDispatcher {

    public MultiChannelNotificationDispatcher(List<NotificationChannel> channels) {
        super(channels);
    }

    @Override
    public void dispatch(Notification notification) {
        if (notification == null) {
            return;
        }
        for (NotificationChannel channel : channels) {
            channel.deliver(notification);
        }
    }
}

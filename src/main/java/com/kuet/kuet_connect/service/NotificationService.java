package com.kuet.kuet_connect.service;

import com.kuet.kuet_connect.dto.NotificationResponseDto;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

public interface NotificationService {

    Page<NotificationResponseDto> getMyNotifications(Pageable pageable);

    long getUnreadCount();

    void markAsRead(Long notificationId);

    void markAllAsRead();
}

package com.kuet.kuet_connect.service.impl;

import com.kuet.kuet_connect.dto.NotificationResponseDto;
import com.kuet.kuet_connect.entity.Notification;
import com.kuet.kuet_connect.exception.ResourceNotFoundException;
import com.kuet.kuet_connect.repository.NotificationRepository;
import com.kuet.kuet_connect.security.SecurityUtils;
import com.kuet.kuet_connect.service.NotificationService;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class NotificationServiceImpl implements NotificationService {

    private final NotificationRepository notificationRepository;
    private final SecurityUtils securityUtils;

    public NotificationServiceImpl(NotificationRepository notificationRepository,
                                   SecurityUtils securityUtils) {
        this.notificationRepository = notificationRepository;
        this.securityUtils = securityUtils;
    }

    @Override
    @Transactional(readOnly = true)
    public Page<NotificationResponseDto> getMyNotifications(Pageable pageable) {
        Long userId = securityUtils.getCurrentUserId()
                .orElseThrow(() -> new AccessDeniedException("Authentication is required."));

        return notificationRepository.findByRecipientIdOrderByCreatedAtDesc(userId, pageable)
                .map(NotificationResponseDto::fromEntity);
    }

    @Override
    @Transactional(readOnly = true)
    public long getUnreadCount() {
        return securityUtils.getCurrentUserId()
                .map(notificationRepository::countByRecipientIdAndReadFalse)
                .orElse(0L);
    }

    @Override
    @Transactional
    public void markAsRead(Long notificationId) {
        Long userId = securityUtils.getCurrentUserId()
                .orElseThrow(() -> new AccessDeniedException("Authentication is required."));

        Notification notification = notificationRepository.findById(notificationId)
                .orElseThrow(() -> new ResourceNotFoundException("Notification not found with ID: " + notificationId));

        if (notification.getRecipient() == null || !notification.getRecipient().getId().equals(userId)) {
            throw new AccessDeniedException("You are not authorized to update this notification.");
        }

        notification.setRead(true);
        notificationRepository.save(notification);
    }

    @Override
    @Transactional
    public void markAllAsRead() {
        Long userId = securityUtils.getCurrentUserId()
                .orElseThrow(() -> new AccessDeniedException("Authentication is required."));

        List<Notification> unread = notificationRepository.findByRecipientIdAndReadFalse(userId);
        unread.forEach(n -> n.setRead(true));
        notificationRepository.saveAll(unread);
    }
}

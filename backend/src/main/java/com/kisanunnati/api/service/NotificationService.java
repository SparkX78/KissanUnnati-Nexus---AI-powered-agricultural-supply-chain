package com.kisanunnati.api.service;

import com.kisanunnati.api.dto.NotificationDTO;

import java.util.List;

public interface NotificationService {
    List<NotificationDTO> getNotificationsForUser(Long userId);
    void addNotification(NotificationDTO notification);
    void markAsRead(String notificationId);
}

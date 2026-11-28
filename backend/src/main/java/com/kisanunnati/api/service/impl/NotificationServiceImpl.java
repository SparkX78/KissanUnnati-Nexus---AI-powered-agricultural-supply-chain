package com.kisanunnati.api.service.impl;

import com.kisanunnati.api.dto.NotificationDTO;
import com.kisanunnati.api.event.KisanPlatformEvent;
import com.kisanunnati.api.service.NotificationService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.event.EventListener;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;

@Slf4j
@Service
public class NotificationServiceImpl implements NotificationService {

    // In-memory persistent user notification queues with capacity cap
    private final Map<Long, List<NotificationDTO>> userNotifications = new ConcurrentHashMap<>();

    @Override
    public List<NotificationDTO> getNotificationsForUser(Long userId) {
        if (userId == null) return Collections.emptyList();
        List<NotificationDTO> list = userNotifications.getOrDefault(userId, Collections.emptyList());
        return new ArrayList<>(list);
    }

    @Override
    public void addNotification(NotificationDTO notification) {
        if (notification.getTargetUserId() == null) return;
        userNotifications.computeIfAbsent(notification.getTargetUserId(), k -> new CopyOnWriteArrayList<>())
                .add(0, notification);
    }

    @Override
    public void markAsRead(String notificationId) {
        for (List<NotificationDTO> list : userNotifications.values()) {
            for (NotificationDTO n : list) {
                if (n.getId().equals(notificationId)) {
                    n.setRead(true);
                    return;
                }
            }
        }
    }

    @Async
    @EventListener
    public void handlePlatformEvent(KisanPlatformEvent event) {
        log.info("NotificationService received event: {}", event.getEventType());
        if (event.getTargetUserId() != null) {
            NotificationDTO notif = NotificationDTO.builder()
                    .id(UUID.randomUUID().toString())
                    .type(event.getEventType())
                    .title(formatTitle(event.getEventType()))
                    .message(event.getMessage())
                    .targetUserId(event.getTargetUserId())
                    .read(false)
                    .timestamp(event.getTimestamp() != null ? event.getTimestamp() : LocalDateTime.now())
                    .build();
            addNotification(notif);
        }
    }

    private String formatTitle(String eventType) {
        if (eventType == null) return "System Notification";
        return switch (eventType) {
            case "PROCUREMENT_REQUEST_CREATED" -> "New Procurement Offer";
            case "OFFER_ACCEPTED" -> "Offer Accepted";
            case "OFFER_REJECTED" -> "Offer Declined";
            case "SHIPMENT_STATUS_UPDATED" -> "Shipment Status Update";
            case "DELIVERY_COMPLETED" -> "Delivery Confirmed";
            default -> "Platform Update";
        };
    }
}

package com.kisanunnati.api.event;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.Map;

/**
 * Universal platform event model for asynchronous processing, Kafka publishing, and notifications.
 */
@Getter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class KisanPlatformEvent {
    private String eventId;
    private String eventType; // e.g. "PROCUREMENT_REQUEST_CREATED", "OFFER_ACCEPTED", "SHIPMENT_STATUS_UPDATED", "DELIVERY_COMPLETED"
    private Long entityId;
    private String entityType; // "PRODUCE_LISTING", "SELLER_OFFER", "SHIPMENT", "MARKET_PRICE"
    private Long actorUserId;
    private Long targetUserId;
    private String message;
    private Map<String, Object> payload;
    private LocalDateTime timestamp;
}

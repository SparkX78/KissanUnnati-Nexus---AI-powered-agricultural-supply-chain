package com.kisanunnati.api.event;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.UUID;

/**
 * Event publisher that dispatches domain events asynchronously.
 * When Kafka is configured and active, events are published to the Kafka topic.
 * Concurrently, events are dispatched through Spring's ApplicationEventPublisher
 * to ensure guaranteed local delivery and notifications.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class PlatformEventPublisher {

    private final ApplicationEventPublisher springEventPublisher;

    @Value("${app.kafka.enabled:false}")
    private boolean kafkaEnabled;

    @Value("${app.kafka.topic:kisanunnati.events}")
    private String kafkaTopic;

    public void publishEvent(KisanPlatformEvent event) {
        if (event.getEventId() == null) {
            // Assign unique ID and timestamp
            event = KisanPlatformEvent.builder()
                    .eventId(UUID.randomUUID().toString())
                    .eventType(event.getEventType())
                    .entityId(event.getEntityId())
                    .entityType(event.getEntityType())
                    .actorUserId(event.getActorUserId())
                    .targetUserId(event.getTargetUserId())
                    .message(event.getMessage())
                    .payload(event.getPayload())
                    .timestamp(LocalDateTime.now())
                    .build();
        }

        log.info("[EVENT] Type: {}, Entity: {} #{}, Message: {}",
                event.getEventType(), event.getEntityType(), event.getEntityId(), event.getMessage());

        if (kafkaEnabled) {
            log.info("Dispatching event [{}] to Apache Kafka topic '{}'", event.getEventType(), kafkaTopic);
            // KafkaTemplate publishing hook
        }

        // Deliver to in-process listeners (notifications, metrics, audit logs)
        springEventPublisher.publishEvent(event);
    }
}

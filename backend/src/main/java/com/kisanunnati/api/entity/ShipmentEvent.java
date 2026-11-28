package com.kisanunnati.api.entity;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Audit log and event timeline for shipment milestones and GPS / check-in events.
 */
@Entity
@Table(name = "shipment_events", indexes = {
    @Index(name = "idx_shipment_events_shipment_id", columnList = "shipment_id"),
    @Index(name = "idx_shipment_events_event_time", columnList = "event_time")
})
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ShipmentEvent {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "shipment_id", nullable = false)
    private Shipment shipment;

    @Column(nullable = false, length = 40)
    private String status;

    @Column(length = 200)
    private String location;

    @Column(name = "latitude")
    private BigDecimal latitude;

    @Column(name = "longitude")
    private BigDecimal longitude;

    @Column(length = 500)
    private String description;

    @CreationTimestamp
    @Column(name = "event_time", nullable = false, updatable = false)
    private LocalDateTime eventTime;
}

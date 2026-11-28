package com.kisanunnati.api.entity;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * Shipment entity representing agricultural freight lifecycle tracking.
 */
@Entity
@Table(name = "shipments", indexes = {
    @Index(name = "idx_transport_job_id", columnList = "transport_job_id"),
    @Index(name = "idx_status", columnList = "status"),
    @Index(name = "idx_created_at", columnList = "created_at")
})
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Shipment {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "transport_job_id", nullable = false, unique = true)
    private TransportJob transportJob;

    @Column(length = 100)
    private String referenceNumber;

    @Column(length = 100)
    private String crop;

    @Column(nullable = false)
    private BigDecimal quantity;

    @Column(length = 20)
    @Builder.Default
    private String unit = "quintal";

    @Column(length = 200)
    private String origin;

    @Column(length = 200)
    private String destination;

    @Builder.Default
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 40)
    private ShipmentStatus status = ShipmentStatus.PENDING;

    @Column(length = 100)
    private String logisticsPartner;

    @Column(length = 50)
    private String vehicleNumber;

    @Column(nullable = false)
    private LocalDate dispatchDate;

    @Column(nullable = false)
    private LocalDate expectedDelivery;

    @Column
    private LocalDate actualDelivery;

    @Column(length = 200)
    private String buyerName;

    @Column
    private BigDecimal amount;

    @Column(name = "current_lat")
    private BigDecimal currentLat;

    @Column(name = "current_lng")
    private BigDecimal currentLng;

    @Column(name = "estimated_hours_remaining")
    private BigDecimal estimatedHoursRemaining;

    @Column(name = "route_summary", length = 500)
    private String routeSummary;

    @OneToMany(mappedBy = "shipment", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.LAZY)
    @Builder.Default
    private List<ShipmentEvent> events = new ArrayList<>();

    @CreationTimestamp
    @Column(nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @UpdateTimestamp
    @Column(nullable = false)
    private LocalDateTime updatedAt;

    public enum ShipmentStatus {
        PENDING,
        ACCEPTED,
        REJECTED,
        CONFIRMED,
        LOGISTICS_ASSIGNED,
        PICKED_UP,
        IN_TRANSIT,
        OUT_FOR_DELIVERY,
        DELIVERED,
        CANCELLED
    }
}

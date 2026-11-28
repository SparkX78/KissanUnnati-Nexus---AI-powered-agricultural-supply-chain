package com.kisanunnati.api.entity;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * TransportJob entity representing logistics/transport tasks for moving produce.
 */
@Entity
@Table(name = "transport_jobs", indexes = {
    @Index(name = "idx_listing_id", columnList = "listing_id"),
    @Index(name = "idx_assigned_to", columnList = "assigned_to"),
    @Index(name = "idx_status", columnList = "status"),
    @Index(name = "idx_created_at", columnList = "created_at")
})
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class TransportJob {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "listing_id", nullable = false)
    private ProduceListing listing;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "assigned_to")
    private User assignedTo;

    @Column(nullable = false)
    private BigDecimal quantity;

    @Column(length = 200)
    private String pickupLocation;

    @Column(length = 200)
    private String dropLocation;

    @Column(nullable = false)
    private LocalDate scheduledDate;

    @Column(nullable = false)
    private BigDecimal paymentAmount;

    @Builder.Default
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private JobStatus status = JobStatus.OPEN;

    @Column(length = 50)
    private String vehicleType;

    @Column(length = 50)
    private String vehicleNumber;

    @Column(length = 100)
    private String distance;

    @CreationTimestamp
    @Column(nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @UpdateTimestamp
    @Column(nullable = false)
    private LocalDateTime updatedAt;

    @Column
    private LocalDateTime pickedUpAt;

    @Column
    private LocalDateTime deliveredAt;

    public enum JobStatus {
        OPEN, ASSIGNED, PICKED_UP, DELIVERED, CANCELLED
    }
}

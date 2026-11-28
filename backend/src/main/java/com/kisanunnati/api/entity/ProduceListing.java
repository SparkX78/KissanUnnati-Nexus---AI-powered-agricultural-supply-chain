package com.kisanunnati.api.entity;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * ProduceListing entity representing crops/produce posted by farmers for sale.
 */
@Entity
@Table(name = "produce_listings", indexes = {
    @Index(name = "idx_farmer_id", columnList = "farmer_id"),
    @Index(name = "idx_status", columnList = "status"),
    @Index(name = "idx_category", columnList = "category"),
    @Index(name = "idx_created_at", columnList = "created_at")
})
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ProduceListing {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "farmer_id", nullable = false)
    private User farmer;

    @Column(nullable = false, length = 100)
    private String crop;

    @Column(length = 100)
    private String variety;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private ProduceCategory category;

    @Column(nullable = false)
    private BigDecimal quantityAvailable;

    @Column(nullable = false, length = 20)
    private String unit;

    @Column(nullable = false)
    private BigDecimal askingPrice;

    @Column(length = 500)
    private String description;

    @Builder.Default
    @Column(name = "certified_organic", nullable = false)
    private boolean certifiedOrganic = false;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private QualityGrade quality;

    @Column(nullable = false)
    private LocalDate harvestDate;

    @Column(nullable = false)
    private LocalDate availableFrom;

    @Column(length = 200)
    private String location;

    @Builder.Default
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private ListingStatus status = ListingStatus.AVAILABLE;

    @Builder.Default
    @Column(nullable = false)
    private Integer offersCount = 0;

    @CreationTimestamp
    @Column(nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @UpdateTimestamp
    @Column(nullable = false)
    private LocalDateTime updatedAt;

    @Column
    private LocalDateTime expiresAt;

    public enum ProduceCategory {
        GRAIN, VEGETABLE, FRUIT, PULSE, OILSEED, SPICE
    }

    public enum QualityGrade {
        GRADE_A, GRADE_B, GRADE_C
    }

    public enum ListingStatus {
        AVAILABLE, OFFER_RECEIVED, SOLD, EXPIRED
    }
}

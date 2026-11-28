package com.kisanunnati.api.entity;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * MarketPrice entity representing genuine agricultural market prices (AGMARKNET/data.gov.in)
 * including district, mandi, modal price, min/max prices and historical updates.
 */
@Entity
@Table(name = "market_prices", indexes = {
    @Index(name = "idx_crop", columnList = "crop"),
    @Index(name = "idx_mandi", columnList = "mandi"),
    @Index(name = "idx_state", columnList = "state"),
    @Index(name = "idx_district", columnList = "district"),
    @Index(name = "idx_arrival_date", columnList = "arrival_date")
})
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class MarketPrice {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 100)
    private String crop;

    @Column(length = 100)
    private String variety;

    @Column(nullable = false)
    private BigDecimal price; // modal price or prevailing price

    @Column(length = 20)
    private String unit;

    @Column
    private BigDecimal priceChange;

    @Column(length = 100)
    private String mandi;

    @Column(length = 100)
    private String district;

    @Column(length = 100)
    private String state;

    @Column(name = "min_price")
    private BigDecimal minPrice;

    @Column(name = "max_price")
    private BigDecimal maxPrice;

    @Column(name = "modal_price")
    private BigDecimal modalPrice;

    @Column(length = 100)
    @Builder.Default
    private String source = "AGMARKNET";

    @Column(name = "arrival_date")
    private LocalDate arrivalDate;

    @CreationTimestamp
    @Column(nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @UpdateTimestamp
    @Column(nullable = false)
    private LocalDateTime updatedAt;

    @Column
    private LocalDateTime lastUpdated;
}

package com.kisanunnati.api.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * DTO for ProduceListing entity.
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@JsonInclude(JsonInclude.Include.NON_NULL)
public class ProduceListingDTO {

    private Long id;
    private Long farmerId;
    private String farmerName;
    private String farmerLocation;
    private String crop;
    private String variety;
    private String category;
    private BigDecimal quantityAvailable;
    private String unit;
    private BigDecimal askingPrice;
    private String description;
    private boolean certifiedOrganic;
    private String quality;
    private LocalDate harvestDate;
    private LocalDate availableFrom;
    private String location;
    private String status;
    private Integer offersCount;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    private LocalDateTime expiresAt;
}

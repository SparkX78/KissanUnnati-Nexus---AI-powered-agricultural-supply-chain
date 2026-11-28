package com.kisanunnati.api.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * DTO for MarketPrice entity with genuine agricultural data attributes.
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@JsonInclude(JsonInclude.Include.NON_NULL)
public class MarketPriceDTO {

    private Long id;
    private String crop;
    private String variety;
    private BigDecimal price;
    private String unit;
    private BigDecimal priceChange;
    private String mandi;
    private String district;
    private String state;
    private BigDecimal minPrice;
    private BigDecimal maxPrice;
    private BigDecimal modalPrice;
    private String source;
    private LocalDate arrivalDate;
    private LocalDateTime lastUpdated;
}

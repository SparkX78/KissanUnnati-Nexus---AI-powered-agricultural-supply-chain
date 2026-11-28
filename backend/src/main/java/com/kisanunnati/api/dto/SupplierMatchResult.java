package com.kisanunnati.api.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.*;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.time.LocalDate;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@JsonInclude(JsonInclude.Include.NON_NULL)
public class SupplierMatchResult {

    private Long listingId;
    private Long farmerId;
    private String farmerName;
    private String crop;
    private String variety;
    private String quality;
    private BigDecimal askingPrice;
    private BigDecimal quantityAvailable;
    private String unit;
    private String location;
    private String description;
    private LocalDate harvestDate;
    private LocalDate availableFrom;
    private boolean certifiedOrganic;
    private double matchScore; // 0.0 - 100.0
    private Double semanticSimilarity; // cosine similarity, never a success probability
    private String rankMethod;
    private List<String> reasons;
    private Map<String, Boolean> constraintsSatisfied;
}

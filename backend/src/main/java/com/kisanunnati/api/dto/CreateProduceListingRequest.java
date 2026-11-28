package com.kisanunnati.api.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * DTO for creating or updating a ProduceListing.
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CreateProduceListingRequest {

    @NotBlank(message = "Crop name is required")
    private String crop;

    private String variety;

    @NotBlank(message = "Category is required")
    private String category; // GRAIN, VEGETABLE, FRUIT, PULSE, OILSEED, SPICE

    @NotNull(message = "Quantity is required")
    @DecimalMin(value = "0.01", message = "Quantity must be greater than 0")
    private BigDecimal quantityAvailable;

    @NotBlank(message = "Unit is required")
    private String unit;

    @NotNull(message = "Asking price is required")
    @DecimalMin(value = "0.01", message = "Price must be greater than 0")
    private BigDecimal askingPrice;

    private String description;

    private Boolean certifiedOrganic;

    @NotBlank(message = "Quality grade is required")
    private String quality; // GRADE_A, GRADE_B, GRADE_C

    @NotNull(message = "Harvest date is required")
    private LocalDate harvestDate;

    @NotNull(message = "Available from date is required")
    private LocalDate availableFrom;

    private String location;
}

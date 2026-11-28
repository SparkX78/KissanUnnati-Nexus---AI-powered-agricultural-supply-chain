package com.kisanunnati.api.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import lombok.*;

import java.math.BigDecimal;

/**
 * DTO for creating or updating a SellerOffer.
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CreateSellerOfferRequest {

    @NotNull(message = "Listing ID is required")
    private Long listingId;

    @NotNull(message = "Quantity is required")
    @DecimalMin(value = "0.01", message = "Quantity must be greater than 0")
    private BigDecimal quantity;

    @NotNull(message = "Offered price is required")
    @DecimalMin(value = "0.01", message = "Price must be greater than 0")
    private BigDecimal offeredPrice;

    private String message;

    private String deliveryLocation;
}

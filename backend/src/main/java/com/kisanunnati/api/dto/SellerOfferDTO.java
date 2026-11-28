package com.kisanunnati.api.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * DTO for SellerOffer entity.
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@JsonInclude(JsonInclude.Include.NON_NULL)
public class SellerOfferDTO {

    private Long id;
    private Long listingId;
    private String crop;
    private String farmerName;
    private String farmerLocation;
    private Long sellerId;
    private String sellerName;
    private String sellerCompany;
    private BigDecimal quantity;
    private BigDecimal offeredPrice;
    private BigDecimal totalAmount;
    private String message;
    private String deliveryLocation;
    private String status;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    private LocalDateTime acceptedAt;
    private LocalDateTime rejectedAt;
}

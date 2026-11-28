package com.kisanunnati.api.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * DTO for TransportJob entity.
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@JsonInclude(JsonInclude.Include.NON_NULL)
public class TransportJobDTO {

    private Long id;
    private Long listingId;
    private String crop;
    private String farmerName;
    private String pickupLocation;
    private String dropLocation;
    private BigDecimal quantity;
    private LocalDate scheduledDate;
    private BigDecimal paymentAmount;
    private String status;
    private Long assignedTo;
    private String assignedToName;
    private String vehicleType;
    private String vehicleNumber;
    private String distance;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    private LocalDateTime pickedUpAt;
    private LocalDateTime deliveredAt;
}

package com.kisanunnati.api.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

/**
 * DTO for Shipment entity supporting real-time tracking, timeline milestones, and GPS coordinates.
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@JsonInclude(JsonInclude.Include.NON_NULL)
public class ShipmentDTO {

    private Long id;
    private Long transportJobId;
    private String referenceNumber;
    private String crop;
    private BigDecimal quantity;
    private String unit;
    private String origin;
    private String destination;
    private String status;
    private String logisticsPartner;
    private String vehicleNumber;
    private LocalDate dispatchDate;
    private LocalDate expectedDelivery;
    private LocalDate actualDelivery;
    private String buyerName;
    private BigDecimal amount;
    private BigDecimal currentLat;
    private BigDecimal currentLng;
    private BigDecimal estimatedHoursRemaining;
    private String routeSummary;
    private List<ShipmentEventDTO> events;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class ShipmentEventDTO {
        private Long id;
        private String status;
        private String location;
        private BigDecimal latitude;
        private BigDecimal longitude;
        private String description;
        private LocalDateTime eventTime;
    }
}

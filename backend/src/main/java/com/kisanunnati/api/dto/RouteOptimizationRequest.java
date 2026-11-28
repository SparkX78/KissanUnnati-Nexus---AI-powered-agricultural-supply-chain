package com.kisanunnati.api.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.*;

import java.math.BigDecimal;

/**
 * Route optimization request supporting geographic coordinates, named mandis/hubs,
 * vehicle class, and routing criteria.
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class RouteOptimizationRequest {

    @NotBlank(message = "Source location is required")
    private String source;

    @NotBlank(message = "Destination location is required")
    private String destination;

    private Double sourceLat;
    private Double sourceLng;
    private Double destLat;
    private Double destLng;

    private String vehicleType; // Light Commercial Vehicle, Heavy Truck, Mini Van
    private BigDecimal cargoWeight; // Quintals or MT

    @Builder.Default
    private String routingPreference = "TRAFFIC_AWARE"; // "SHORTEST", "FASTEST", "TRAFFIC_AWARE"
}

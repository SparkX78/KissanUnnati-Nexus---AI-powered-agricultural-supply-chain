package com.kisanunnati.api.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.*;

import java.util.List;

/**
 * Route optimization response with genuine geographic routing metadata,
 * alternative routes, Leaflet polyline geometry, and transparent traffic source labeling.
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@JsonInclude(JsonInclude.Include.NON_NULL)
public class RouteOptimizationResponse {

    private String source;
    private String destination;
    private double totalDistanceKm;
    private double estimatedDurationHours;
    private double estimatedFuelCostInr;
    private List<String> path;
    private List<WaypointDTO> waypoints;
    private List<List<Double>> geometry; // [[lat, lng], [lat, lng], ...] for Leaflet polyline
    private String algorithm;
    private boolean reachable;
    private String notes;

    // Traffic Provider and Conditions
    private String trafficProvider;
    private boolean liveTrafficApplied;
    private String congestionLevel; // "LOW", "MODERATE", "HEAVY", "NOT_CONFIGURED"
    private double trafficDelayMinutes;

    // Alternative routes
    private List<AlternativeRouteDTO> alternativeRoutes;

    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class WaypointDTO {
        private String name;
        private double latitude;
        private double longitude;
        private double cumulativeDistanceKm;
    }

    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class AlternativeRouteDTO {
        private String name; // e.g. "Shortest Highway Route", "Fastest Corridor", "Via NH-48"
        private double distanceKm;
        private double durationHours;
        private double fuelCostInr;
        private String congestionLevel;
        private List<List<Double>> geometry;
    }
}

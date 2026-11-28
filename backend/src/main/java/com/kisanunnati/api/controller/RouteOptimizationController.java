package com.kisanunnati.api.controller;

import com.kisanunnati.api.dto.RouteOptimizationRequest;
import com.kisanunnati.api.dto.RouteOptimizationResponse;
import com.kisanunnati.api.dto.TrafficShortestPathRequest;
import com.kisanunnati.api.dto.TrafficShortestPathResponse;
import com.kisanunnati.api.service.RouteOptimizationService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * REST Controller for graph-based logistics route optimization.
 */
@RestController
@RequestMapping("/api/v1")
@Tag(name = "Route Optimization", description = "Dijkstra shortest-path logistics routing endpoints")
@RequiredArgsConstructor
public class RouteOptimizationController {

    private final RouteOptimizationService routeOptimizationService;

    @PostMapping({"/logistics/routes/traffic-shortest-path", "/routes/traffic-shortest-path"})
    @Operation(summary = "Calculate shortest traffic-free route using Dijkstra algorithm (TrafficShortestPath)")
    public ResponseEntity<TrafficShortestPathResponse> calculateTrafficShortestPath(
            @RequestBody(required = false) TrafficShortestPathRequest request) {
        if (request == null) {
            request = TrafficShortestPathRequest.builder().source(1).destination(6).build();
        }
        TrafficShortestPathResponse response = routeOptimizationService.calculateTrafficShortestPath(request);
        return ResponseEntity.ok(response);
    }

    @GetMapping({"/logistics/routes/traffic-shortest-path", "/routes/traffic-shortest-path"})
    @Operation(summary = "Calculate shortest traffic-free route with query parameters")
    public ResponseEntity<TrafficShortestPathResponse> getTrafficShortestPathGet(
            @RequestParam(required = false) Integer source,
            @RequestParam(required = false) Integer destination,
            @RequestParam(required = false, defaultValue = "Ludhiana") String sourceName,
            @RequestParam(required = false, defaultValue = "Mumbai") String destinationName) {
        TrafficShortestPathRequest request = TrafficShortestPathRequest.builder()
                .source(source)
                .destination(destination)
                .sourceName(sourceName)
                .destinationName(destinationName)
                .build();
        return ResponseEntity.ok(routeOptimizationService.calculateTrafficShortestPath(request));
    }

    @PostMapping("/logistics/routes/optimize")
    @Operation(summary = "Calculate shortest path freight corridor between source and destination")
    public ResponseEntity<RouteOptimizationResponse> optimizeRoute(
            @Valid @RequestBody RouteOptimizationRequest request) {
        RouteOptimizationResponse response = routeOptimizationService.optimizeRoute(request);
        return ResponseEntity.ok(response);
    }

    @PostMapping("/ai/route-optimization")
    @Operation(summary = "Route optimization endpoint alias")
    public ResponseEntity<RouteOptimizationResponse> aiRouteOptimization(
            @Valid @RequestBody RouteOptimizationRequest request) {
        RouteOptimizationResponse response = routeOptimizationService.optimizeRoute(request);
        return ResponseEntity.ok(response);
    }

    @GetMapping("/logistics/routes/hubs")
    @Operation(summary = "Get list of available logistics hubs in the road network")
    public ResponseEntity<List<String>> getAvailableHubs() {
        return ResponseEntity.ok(routeOptimizationService.getAvailableHubs());
    }

    @GetMapping("/logistics/routes/preview")
    @Operation(summary = "Public sample route preview for demonstration")
    public ResponseEntity<RouteOptimizationResponse> getPreviewRoute(
            @RequestParam(defaultValue = "Ludhiana") String source,
            @RequestParam(defaultValue = "Delhi") String destination) {
        RouteOptimizationRequest request = RouteOptimizationRequest.builder()
                .source(source)
                .destination(destination)
                .build();
        return ResponseEntity.ok(routeOptimizationService.optimizeRoute(request));
    }
}

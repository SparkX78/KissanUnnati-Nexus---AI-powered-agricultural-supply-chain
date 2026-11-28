package com.kisanunnati.api.service;

import com.kisanunnati.api.dto.RouteOptimizationRequest;
import com.kisanunnati.api.dto.RouteOptimizationResponse;
import com.kisanunnati.api.dto.TrafficShortestPathRequest;
import com.kisanunnati.api.dto.TrafficShortestPathResponse;

import java.util.List;

/**
 * Service for agricultural logistics route optimization using graph theory and Dijkstra's algorithm.
 */
public interface RouteOptimizationService {

    /**
     * Calculates the optimal road freight transit route between source and destination.
     */
    RouteOptimizationResponse optimizeRoute(RouteOptimizationRequest request);

    /**
     * Calculates the fastest traffic-free route using Dijkstra algorithm (TrafficShortestPath).
     */
    TrafficShortestPathResponse calculateTrafficShortestPath(TrafficShortestPathRequest request);

    /**
     * Returns list of supported network logistics hubs.
     */
    List<String> getAvailableHubs();
}

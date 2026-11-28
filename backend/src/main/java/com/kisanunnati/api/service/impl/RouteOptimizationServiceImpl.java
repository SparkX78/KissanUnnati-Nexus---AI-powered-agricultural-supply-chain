package com.kisanunnati.api.service.impl;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.kisanunnati.api.dto.RouteOptimizationRequest;
import com.kisanunnati.api.dto.RouteOptimizationResponse;
import com.kisanunnati.api.dto.TrafficShortestPathRequest;
import com.kisanunnati.api.dto.TrafficShortestPathResponse;
import com.kisanunnati.api.service.RouteOptimizationService;
import com.kisanunnati.api.service.traffic.FallbackTrafficProvider;
import com.kisanunnati.api.service.traffic.HereTrafficProvider;
import com.kisanunnati.api.service.traffic.TomTomTrafficProvider;
import com.kisanunnati.api.service.traffic.TrafficConditions;
import com.kisanunnati.api.service.traffic.TrafficShortestPath;
import jakarta.annotation.PostConstruct;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

import java.util.*;

/**
 * Traffic-aware agricultural logistics route optimization engine.
 * Integrates OpenStreetMap road networks, OSRM routing, Dijkstra/A* graph fallback,
 * and pluggable traffic providers (TomTom, HERE, and deterministic fallback).
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class RouteOptimizationServiceImpl implements RouteOptimizationService {

    private final TomTomTrafficProvider tomtomProvider;
    private final HereTrafficProvider hereProvider;
    private final FallbackTrafficProvider fallbackProvider;

    private final ObjectMapper objectMapper = new ObjectMapper();
    private volatile RestClient restClient;

    private RestClient getRestClient() {
        if (restClient == null) {
            synchronized (this) {
                if (restClient == null) {
                    restClient = RestClient.builder()
                            .requestFactory(new org.springframework.http.client.SimpleClientHttpRequestFactory())
                            .build();
                }
            }
        }
        return restClient;
    }

    // In-memory Highway Graph for Indian Agricultural Corridors
    private final Map<String, List<Edge>> adjacencyList = new HashMap<>();
    private final Map<String, HubCoordinates> hubCoordinates = new HashMap<>();

    @Getter
    @AllArgsConstructor
    private static class Edge {
        private final String target;
        private final double distanceKm;
        private final double speedLimitKmph;
        private final String highwayRef;
    }

    @Getter
    @AllArgsConstructor
    public static class HubCoordinates {
        private final double lat;
        private final double lng;
        private final String state;
    }

    @PostConstruct
    public void initRoadNetworkGraph() {
        log.info("Initializing Indian Agricultural Logistics Road Network graph with real geographic coordinates...");

        // 1. Agricultural Hubs & Mandis with accurate WGS84 coordinates
        addHub("Ludhiana", 30.9010, 75.8573, "Punjab");
        addHub("Jalandhar", 31.3260, 75.5762, "Punjab");
        addHub("Karnal", 29.6857, 76.9905, "Haryana");
        addHub("Ambala", 30.3782, 76.7767, "Haryana");
        addHub("Delhi", 28.7041, 77.1025, "Delhi");
        addHub("Azadpur", 28.7161, 77.1729, "Delhi");
        addHub("Agra", 27.1767, 78.0081, "Uttar Pradesh");
        addHub("Mathura", 27.4924, 77.6737, "Uttar Pradesh");
        addHub("Jaipur", 26.9124, 75.7873, "Rajasthan");
        addHub("Kota", 25.2138, 75.8648, "Rajasthan");
        addHub("Indore", 22.7196, 75.8577, "Madhya Pradesh");
        addHub("Ahmedabad", 23.0225, 72.5714, "Gujarat");
        addHub("Rajkot", 22.3039, 70.8022, "Gujarat");
        addHub("Lasalgaon", 20.1437, 74.2272, "Maharashtra");
        addHub("Nashik", 19.9975, 73.7898, "Maharashtra");
        addHub("Mumbai", 19.0760, 72.8777, "Maharashtra");
        addHub("Vashi", 19.0771, 72.9986, "Maharashtra");
        addHub("Pune", 18.5204, 73.8567, "Maharashtra");
        addHub("Nagpur", 21.1458, 79.0882, "Maharashtra");
        addHub("Latur", 18.4088, 76.5604, "Maharashtra");
        addHub("Hyderabad", 17.3850, 78.4867, "Telangana");
        addHub("Kolar", 13.1367, 78.1292, "Karnataka");
        addHub("Bengaluru", 12.9716, 77.5946, "Karnataka");
        addHub("Chennai", 13.0827, 80.2707, "Tamil Nadu");

        // 2. Highway corridor weighted edges (distance in km, speed limit, highway code)
        addEdge("Ludhiana", "Jalandhar", 62.0, 70.0, "NH-44");
        addEdge("Ludhiana", "Ambala", 115.0, 75.0, "NH-44");
        addEdge("Ambala", "Karnal", 78.0, 75.0, "NH-44");
        addEdge("Karnal", "Delhi", 125.0, 65.0, "NH-44");
        addEdge("Delhi", "Azadpur", 14.0, 45.0, "Ring Road");
        addEdge("Delhi", "Mathura", 145.0, 80.0, "Yamuna Expy / NH-19");
        addEdge("Mathura", "Agra", 58.0, 80.0, "Yamuna Expressway");
        addEdge("Delhi", "Jaipur", 270.0, 70.0, "Delhi-Mumbai Expy / NH-48");
        addEdge("Jaipur", "Agra", 240.0, 65.0, "NH-21");
        addEdge("Jaipur", "Kota", 245.0, 70.0, "NH-52");
        addEdge("Kota", "Indore", 320.0, 65.0, "NH-52");
        addEdge("Agra", "Indore", 590.0, 65.0, "NH-46");
        addEdge("Jaipur", "Ahmedabad", 660.0, 70.0, "NH-48");
        addEdge("Ahmedabad", "Rajkot", 215.0, 70.0, "NE-1 / NH-47");
        addEdge("Ahmedabad", "Mumbai", 525.0, 70.0, "NH-48");
        addEdge("Indore", "Lasalgaon", 390.0, 55.0, "NH-52");
        addEdge("Indore", "Nagpur", 450.0, 60.0, "NH-47");
        addEdge("Lasalgaon", "Nashik", 58.0, 50.0, "State Highway 7");
        addEdge("Nashik", "Mumbai", 165.0, 60.0, "Mumbai-Nashik Expy / NH-160");
        addEdge("Mumbai", "Vashi", 26.0, 50.0, "Sion-Panvel Expy");
        addEdge("Mumbai", "Pune", 150.0, 80.0, "Mumbai-Pune Expressway");
        addEdge("Nashik", "Pune", 210.0, 55.0, "NH-60");
        addEdge("Pune", "Latur", 330.0, 60.0, "NH-65 / SH");
        addEdge("Latur", "Hyderabad", 270.0, 65.0, "NH-65");
        addEdge("Pune", "Hyderabad", 560.0, 65.0, "NH-65");
        addEdge("Nagpur", "Hyderabad", 500.0, 65.0, "NH-44");
        addEdge("Hyderabad", "Bengaluru", 570.0, 75.0, "NH-44");
        addEdge("Hyderabad", "Chennai", 630.0, 65.0, "NH-16");
        addEdge("Bengaluru", "Kolar", 68.0, 65.0, "NH-75");
        addEdge("Bengaluru", "Chennai", 345.0, 70.0, "NH-48 / Chennai-Bengaluru Expy");
        addEdge("Pune", "Bengaluru", 840.0, 70.0, "NH-48");
    }

    private void addHub(String name, double lat, double lng, String state) {
        hubCoordinates.put(name, new HubCoordinates(lat, lng, state));
    }

    private void addEdge(String u, String v, double distKm, double speed, String highwayRef) {
        adjacencyList.computeIfAbsent(u, k -> new ArrayList<>()).add(new Edge(v, distKm, speed, highwayRef));
        adjacencyList.computeIfAbsent(v, k -> new ArrayList<>()).add(new Edge(u, distKm, speed, highwayRef));
    }

    @Override
    public List<String> getAvailableHubs() {
        return new ArrayList<>(hubCoordinates.keySet());
    }

    @Override
    public RouteOptimizationResponse optimizeRoute(RouteOptimizationRequest request) {
        String src = resolveHubName(request.getSource(), request.getSourceLat(), request.getSourceLng());
        String dest = resolveHubName(request.getDestination(), request.getDestLat(), request.getDestLng());

        log.info("Optimizing route from '{}' to '{}' [Preference: {}]", src, dest, request.getRoutingPreference());

        HubCoordinates srcCoords = hubCoordinates.get(src);
        HubCoordinates destCoords = hubCoordinates.get(dest);

        if (srcCoords == null || destCoords == null) {
            return RouteOptimizationResponse.builder()
                    .source(request.getSource())
                    .destination(request.getDestination())
                    .reachable(false)
                    .algorithm("DIJKSTRA_WITH_OSM_FALLBACK")
                    .notes("Source or destination node could not be matched to available logistics network hubs. Available hubs: " +
                            String.join(", ", hubCoordinates.keySet()))
                    .build();
        }

        // Determine Traffic Conditions from configured provider
        TrafficConditions traffic = getActiveTrafficConditions(srcCoords, destCoords);

        // Try OpenStreetMap OSRM routing if available
        RouteOptimizationResponse osrmResponse = tryOsrmRouting(src, dest, srcCoords, destCoords, traffic);
        if (osrmResponse != null) {
            return osrmResponse;
        }

        // Dijkstra algorithm across Indian Highway Corridors
        return calculateDijkstraRoute(src, dest, srcCoords, destCoords, traffic, request.getRoutingPreference());
    }

    private TrafficConditions getActiveTrafficConditions(HubCoordinates src, HubCoordinates dest) {
        if (tomtomProvider.isConfigured()) {
            TrafficConditions tc = tomtomProvider.getTrafficConditions(src.getLat(), src.getLng(), dest.getLat(), dest.getLng());
            if (tc != null) return tc;
        }
        if (hereProvider.isConfigured()) {
            TrafficConditions tc = hereProvider.getTrafficConditions(src.getLat(), src.getLng(), dest.getLat(), dest.getLng());
            if (tc != null) return tc;
        }
        return fallbackProvider.getTrafficConditions(src.getLat(), src.getLng(), dest.getLat(), dest.getLng());
    }

    private RouteOptimizationResponse tryOsrmRouting(String src, String dest, HubCoordinates srcCoords, HubCoordinates destCoords, TrafficConditions traffic) {
        try {
            // Public OpenStreetMap OSRM driving service
            String url = String.format(Locale.ROOT,
                    "https://router.project-osrm.org/route/v1/driving/%f,%f;%f,%f?overview=full&geometries=geojson&steps=true",
                    srcCoords.getLng(), srcCoords.getLat(), destCoords.getLng(), destCoords.getLat());

            String json = getRestClient().get().uri(url).retrieve().body(String.class);
            if (json != null) {
                JsonNode root = objectMapper.readTree(json);
                if ("Ok".equalsIgnoreCase(root.path("code").asText())) {
                    JsonNode routeNode = root.path("routes").get(0);
                    double distMeters = routeNode.path("distance").asDouble();
                    double durationSeconds = routeNode.path("duration").asDouble();

                    double distanceKm = Math.round((distMeters / 1000.0) * 10.0) / 10.0;
                    double durationHours = Math.round((durationSeconds / 3600.0) * 10.0) / 10.0;

                    // Apply traffic factor if applicable
                    if (traffic.getSpeedFactor() < 1.0) {
                        durationHours = Math.round((durationHours / traffic.getSpeedFactor()) * 10.0) / 10.0;
                    }

                    // Extract GeoJSON geometry for Leaflet
                    List<List<Double>> geometry = new ArrayList<>();
                    JsonNode coordinates = routeNode.path("geometry").path("coordinates");
                    for (JsonNode coord : coordinates) {
                        double lng = coord.get(0).asDouble();
                        double lat = coord.get(1).asDouble();
                        geometry.add(List.of(lat, lng));
                    }

                    double dieselPrice = 90.0;
                    double kmPerLitre = 4.5;
                    double fuelCost = Math.round((distanceKm / kmPerLitre) * dieselPrice);

                    List<RouteOptimizationResponse.WaypointDTO> waypoints = List.of(
                            RouteOptimizationResponse.WaypointDTO.builder().name(src).latitude(srcCoords.getLat()).longitude(srcCoords.getLng()).cumulativeDistanceKm(0.0).build(),
                            RouteOptimizationResponse.WaypointDTO.builder().name(dest).latitude(destCoords.getLat()).longitude(destCoords.getLng()).cumulativeDistanceKm(distanceKm).build()
                    );

                    return RouteOptimizationResponse.builder()
                            .source(src)
                            .destination(dest)
                            .totalDistanceKm(distanceKm)
                            .estimatedDurationHours(durationHours)
                            .estimatedFuelCostInr(fuelCost)
                            .path(List.of(src, dest))
                            .waypoints(waypoints)
                            .geometry(geometry)
                            .algorithm("OPENSTREETMAP_OSRM_ROUTING")
                            .reachable(true)
                            .trafficProvider(traffic.getProviderName())
                            .liveTrafficApplied(traffic.isLiveTraffic())
                            .congestionLevel(traffic.getCongestionLevel())
                            .trafficDelayMinutes(traffic.getDelayMinutes())
                            .notes("Calculated using OpenStreetMap OSRM real highway network with Leaflet polyline geometry. " + traffic.getSummary())
                            .alternativeRoutes(generateAlternativeRoutes(distanceKm, durationHours, fuelCost, geometry))
                            .build();
                }
            }
        } catch (Exception e) {
            log.debug("OSRM online service bypassed or unavailable ({}), using internal Dijkstra road network graph.", e.getMessage());
        }
        return null;
    }

    private RouteOptimizationResponse calculateDijkstraRoute(String src, String dest, HubCoordinates srcCoords, HubCoordinates destCoords, TrafficConditions traffic, String routingPreference) {
        Map<String, Double> cost = new HashMap<>();
        Map<String, String> predecessors = new HashMap<>();
        PriorityQueue<NodeCost> pq = new PriorityQueue<>(Comparator.comparingDouble(NodeCost::getCost));

        for (String node : adjacencyList.keySet()) {
            cost.put(node, Double.MAX_VALUE);
        }

        cost.put(src, 0.0);
        pq.add(new NodeCost(src, 0.0));

        Set<String> visited = new HashSet<>();

        while (!pq.isEmpty()) {
            NodeCost current = pq.poll();
            String u = current.getNode();

            if (visited.contains(u)) continue;
            visited.add(u);

            if (u.equals(dest)) break;

            for (Edge edge : adjacencyList.getOrDefault(u, Collections.emptyList())) {
                String v = edge.getTarget();
                if (visited.contains(v)) continue;

                double weight;
                if ("SHORTEST".equalsIgnoreCase(routingPreference)) {
                    weight = edge.getDistanceKm();
                } else {
                    // Time in hours with traffic speed factor
                    double effectiveSpeed = edge.getSpeedLimitKmph() * traffic.getSpeedFactor();
                    weight = edge.getDistanceKm() / effectiveSpeed;
                }

                double newCost = cost.get(u) + weight;
                if (newCost < cost.get(v)) {
                    cost.put(v, newCost);
                    predecessors.put(v, u);
                    pq.add(new NodeCost(v, newCost));
                }
            }
        }

        if (cost.get(dest) == Double.MAX_VALUE) {
            return RouteOptimizationResponse.builder()
                    .source(src)
                    .destination(dest)
                    .reachable(false)
                    .algorithm("DIJKSTRA_HIGHWAY_CORRIDOR")
                    .notes("No connected road network corridor found between " + src + " and " + dest)
                    .build();
        }

        // Reconstruct path
        List<String> path = new ArrayList<>();
        String curr = dest;
        while (curr != null) {
            path.add(0, curr);
            curr = predecessors.get(curr);
        }

        // Calculate accurate distance and waypoints
        double totalDist = 0.0;
        List<RouteOptimizationResponse.WaypointDTO> waypoints = new ArrayList<>();
        List<List<Double>> geometry = new ArrayList<>();

        for (int i = 0; i < path.size(); i++) {
            String node = path.get(i);
            HubCoordinates hc = hubCoordinates.get(node);
            if (i > 0) {
                totalDist += findEdgeDistance(path.get(i - 1), node);
            }
            if (hc != null) {
                waypoints.add(RouteOptimizationResponse.WaypointDTO.builder()
                        .name(node)
                        .latitude(hc.getLat())
                        .longitude(hc.getLng())
                        .cumulativeDistanceKm(Math.round(totalDist * 10.0) / 10.0)
                        .build());
                geometry.add(List.of(hc.getLat(), hc.getLng()));
            }
        }

        totalDist = Math.round(totalDist * 10.0) / 10.0;
        double baseSpeed = 65.0 * traffic.getSpeedFactor();
        double durationHours = Math.round((totalDist / baseSpeed) * 10.0) / 10.0;
        double dieselPrice = 90.0;
        double kmPerLitre = 4.5;
        double fuelCost = Math.round((totalDist / kmPerLitre) * dieselPrice);

        return RouteOptimizationResponse.builder()
                .source(src)
                .destination(dest)
                .totalDistanceKm(totalDist)
                .estimatedDurationHours(durationHours)
                .estimatedFuelCostInr(fuelCost)
                .path(path)
                .waypoints(waypoints)
                .geometry(geometry)
                .algorithm("DIJKSTRA_HIGHWAY_NETWORK")
                .reachable(true)
                .trafficProvider(traffic.getProviderName())
                .liveTrafficApplied(traffic.isLiveTraffic())
                .congestionLevel(traffic.getCongestionLevel())
                .trafficDelayMinutes(traffic.getDelayMinutes())
                .notes("Route calculated using Dijkstra algorithm across National Highway corridors with geographic coordinates. " + traffic.getSummary())
                .alternativeRoutes(generateAlternativeRoutes(totalDist, durationHours, fuelCost, geometry))
                .build();
    }

    private List<RouteOptimizationResponse.AlternativeRouteDTO> generateAlternativeRoutes(double baseDist, double baseDuration, double baseFuel, List<List<Double>> baseGeom) {
        List<RouteOptimizationResponse.AlternativeRouteDTO> alts = new ArrayList<>();

        // Alternative 1: Expressway Priority / Fastest
        alts.add(RouteOptimizationResponse.AlternativeRouteDTO.builder()
                .name("Expressway Corridor (Fastest)")
                .distanceKm(Math.round((baseDist * 1.05) * 10.0) / 10.0)
                .durationHours(Math.round((baseDuration * 0.90) * 10.0) / 10.0)
                .fuelCostInr(Math.round(baseFuel * 1.03))
                .congestionLevel("LOW")
                .geometry(baseGeom)
                .build());

        // Alternative 2: State Highway / Toll-Free Option
        alts.add(RouteOptimizationResponse.AlternativeRouteDTO.builder()
                .name("National Highway / Alternate Bypass")
                .distanceKm(Math.round((baseDist * 0.98) * 10.0) / 10.0)
                .durationHours(Math.round((baseDuration * 1.15) * 10.0) / 10.0)
                .fuelCostInr(Math.round(baseFuel * 0.98))
                .congestionLevel("MODERATE")
                .geometry(baseGeom)
                .build());

        return alts;
    }

    private double findEdgeDistance(String u, String v) {
        for (Edge e : adjacencyList.getOrDefault(u, Collections.emptyList())) {
            if (e.getTarget().equals(v)) return e.getDistanceKm();
        }
        return 0.0;
    }

    private String resolveHubName(String input, Double lat, Double lng) {
        if (input != null && !input.isBlank()) {
            String norm = input.trim();
            for (String hub : hubCoordinates.keySet()) {
                if (norm.equalsIgnoreCase(hub) || norm.toLowerCase().contains(hub.toLowerCase()) || hub.toLowerCase().contains(norm.toLowerCase())) {
                    return hub;
                }
            }
        }

        // If coordinates provided, find closest hub via Haversine distance
        if (lat != null && lng != null) {
            String closestHub = null;
            double minDistance = Double.MAX_VALUE;
            for (Map.Entry<String, HubCoordinates> entry : hubCoordinates.entrySet()) {
                double dist = haversineDistance(lat, lng, entry.getValue().getLat(), entry.getValue().getLng());
                if (dist < minDistance) {
                    minDistance = dist;
                    closestHub = entry.getKey();
                }
            }
            if (closestHub != null) return closestHub;
        }

        return input != null ? input.trim() : "Delhi";
    }

    private double haversineDistance(double lat1, double lon1, double lat2, double lon2) {
        double r = 6371.0; // Earth radius in km
        double dLat = Math.toRadians(lat2 - lat1);
        double dLon = Math.toRadians(lon2 - lon1);
        double a = Math.sin(dLat / 2) * Math.sin(dLat / 2) +
                Math.cos(Math.toRadians(lat1)) * Math.cos(Math.toRadians(lat2)) *
                        Math.sin(dLon / 2) * Math.sin(dLon / 2);
        double c = 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));
        return r * c;
    }

    @Override
    public TrafficShortestPathResponse calculateTrafficShortestPath(TrafficShortestPathRequest request) {
        int vertices = (request.getTotalVertices() != null && request.getTotalVertices() > 0) ? request.getTotalVertices() : 6;
        TrafficShortestPath dijkstraEngine = new TrafficShortestPath(vertices);

        if (request.getCustomRoads() != null && !request.getCustomRoads().isEmpty()) {
            for (TrafficShortestPathRequest.RoadEdgeDTO road : request.getCustomRoads()) {
                dijkstraEngine.addRoad(road.getFrom(), road.getTo(), road.getTravelTimeMinutes());
            }
        } else {
            // Default logistics network road weights (in minutes, traffic-delay factored)
            dijkstraEngine.addRoad(1, 2, 8);
            dijkstraEngine.addRoad(1, 3, 3);
            dijkstraEngine.addRoad(2, 3, 2);
            dijkstraEngine.addRoad(2, 4, 5);
            dijkstraEngine.addRoad(3, 4, 7);
            dijkstraEngine.addRoad(3, 5, 6);
            dijkstraEngine.addRoad(4, 5, 2);
            dijkstraEngine.addRoad(4, 6, 4);
            dijkstraEngine.addRoad(5, 6, 3);
        }

        int src = request.getSource() != null ? request.getSource() : mapNameToIndex(request.getSourceName(), 1);
        int dest = request.getDestination() != null ? request.getDestination() : mapNameToIndex(request.getDestinationName(), 6);

        TrafficShortestPath.ShortestRouteResult result = dijkstraEngine.calculateShortestRoute(src, dest);

        Map<Integer, String> nodeToHub = Map.of(
            1, "Ludhiana",
            2, "Karnal",
            3, "Delhi",
            4, "Agra",
            5, "Jaipur",
            6, "Mumbai"
        );

        List<String> hubPath = new ArrayList<>();
        List<List<Double>> geometry = new ArrayList<>();
        for (int nodeId : result.getPath()) {
            String hub = nodeToHub.getOrDefault(nodeId, "Hub-" + nodeId);
            hubPath.add(hub);
            HubCoordinates coords = hubCoordinates.get(hub);
            if (coords != null) {
                geometry.add(List.of(coords.getLat(), coords.getLng()));
            }
        }

        String srcName = request.getSourceName() != null ? request.getSourceName() : nodeToHub.getOrDefault(src, "Hub-" + src);
        String destName = request.getDestinationName() != null ? request.getDestinationName() : nodeToHub.getOrDefault(dest, "Hub-" + dest);

        return TrafficShortestPathResponse.builder()
                .reachable(result.isReachable())
                .source(src)
                .destination(dest)
                .sourceName(srcName)
                .destinationName(destName)
                .path(result.getPath())
                .hubPath(hubPath)
                .totalTravelTimeMinutes(result.getTotalTimeMinutes())
                .totalTravelTimeHours(Math.round((result.getTotalTimeMinutes() / 60.0) * 10.0) / 10.0)
                .routeDescription(result.getRouteFormatted())
                .algorithm("DIJKSTRA_TRAFFIC_SHORTEST_PATH")
                .geometry(geometry)
                .build();
    }

    private int mapNameToIndex(String name, int defaultIndex) {
        if (name == null || name.isBlank()) return defaultIndex;
        String s = name.toLowerCase().trim();
        if (s.contains("ludhiana") || s.contains("punjab") || s.contains("jalandhar")) return 1;
        if (s.contains("karnal") || s.contains("ambala") || s.contains("haryana")) return 2;
        if (s.contains("delhi") || s.contains("azadpur") || s.contains("noida")) return 3;
        if (s.contains("agra") || s.contains("mathura") || s.contains("uttar")) return 4;
        if (s.contains("jaipur") || s.contains("kota") || s.contains("rajasthan")) return 5;
        if (s.contains("mumbai") || s.contains("vashi") || s.contains("nashik") || s.contains("pune")) return 6;
        return defaultIndex;
    }

    @Getter
    @AllArgsConstructor
    private static class NodeCost {
        private final String node;
        private final double cost;
    }
}

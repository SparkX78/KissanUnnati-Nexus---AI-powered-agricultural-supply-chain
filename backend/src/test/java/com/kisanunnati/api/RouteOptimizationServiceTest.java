package com.kisanunnati.api;

import com.kisanunnati.api.dto.RouteOptimizationRequest;
import com.kisanunnati.api.dto.RouteOptimizationResponse;
import com.kisanunnati.api.service.impl.RouteOptimizationServiceImpl;
import com.kisanunnati.api.service.traffic.FallbackTrafficProvider;
import com.kisanunnati.api.service.traffic.HereTrafficProvider;
import com.kisanunnati.api.service.traffic.TomTomTrafficProvider;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

@ExtendWith(MockitoExtension.class)
public class RouteOptimizationServiceTest {

    @Mock
    private TomTomTrafficProvider tomtomProvider;

    @Mock
    private HereTrafficProvider hereProvider;

    @Spy
    private FallbackTrafficProvider fallbackProvider = new FallbackTrafficProvider();

    @InjectMocks
    private RouteOptimizationServiceImpl service;

    @BeforeEach
    void setUp() {
        service.initRoadNetworkGraph();
    }

    @Test
    @DisplayName("Dijkstra route optimization between Ludhiana and Delhi should find connected corridor")
    void testOptimizeRouteLudhianaToDelhi() {
        RouteOptimizationRequest req = RouteOptimizationRequest.builder()
                .source("Ludhiana")
                .destination("Delhi")
                .routingPreference("TRAFFIC_AWARE")
                .build();

        RouteOptimizationResponse res = service.optimizeRoute(req);

        assertNotNull(res);
        assertTrue(res.isReachable());
        assertTrue(res.getTotalDistanceKm() > 250.0);
        assertTrue(res.getTotalDistanceKm() < 400.0);
        assertNotNull(res.getPath());
        assertTrue(res.getPath().contains("Ludhiana"));
        assertTrue(res.getPath().contains("Delhi"));
        assertNotNull(res.getWaypoints());
        assertFalse(res.getWaypoints().isEmpty());
        assertNotNull(res.getTrafficProvider());
    }

    @Test
    @DisplayName("Route query for available hubs should list major Indian agricultural nodes")
    void testGetAvailableHubs() {
        List<String> hubs = service.getAvailableHubs();
        assertNotNull(hubs);
        assertTrue(hubs.contains("Ludhiana"));
        assertTrue(hubs.contains("Delhi"));
        assertTrue(hubs.contains("Nashik"));
        assertTrue(hubs.contains("Mumbai"));
        assertTrue(hubs.contains("Bengaluru"));
    }
}

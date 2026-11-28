package com.kisanunnati.api.service.impl;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.kisanunnati.api.entity.MarketPrice;
import com.kisanunnati.api.entity.ProduceListing;
import com.kisanunnati.api.entity.Shipment;
import com.kisanunnati.api.entity.User;
import com.kisanunnati.api.repository.MarketPriceRepository;
import com.kisanunnati.api.repository.ProduceListingRepository;
import com.kisanunnati.api.repository.ShipmentRepository;
import com.kisanunnati.api.repository.UserRepository;
import com.kisanunnati.api.service.AiAssistantService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

import java.util.*;

@Slf4j
@Service
@RequiredArgsConstructor
public class AiAssistantServiceImpl implements AiAssistantService {

    private final MarketPriceRepository marketPriceRepository;
    private final ProduceListingRepository produceListingRepository;
    private final ShipmentRepository shipmentRepository;
    private final UserRepository userRepository;

    @Value("${app.ai-service.url:http://localhost:8000}")
    private String aiServiceUrl;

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
    private final ObjectMapper objectMapper = new ObjectMapper();

    @Override
    public Map<String, Object> askAssistant(String query, String userEmail) {
        // 1. Fetch real context from PostgreSQL
        List<MarketPrice> prices = marketPriceRepository.findAll(PageRequest.of(0, 15)).getContent();
        List<ProduceListing> listings = produceListingRepository.findAllAvailable(PageRequest.of(0, 10)).getContent();
        List<Shipment> shipments = shipmentRepository.findAll(PageRequest.of(0, 10)).getContent();

        User user = null;
        if (userEmail != null && !userEmail.isBlank()) {
            user = userRepository.findByEmail(userEmail).orElse(null);
        }
        String role = user != null ? user.getRole().name() : "USER";

        // Convert to payload maps
        List<Map<String, Object>> priceMaps = prices.stream().map(p -> {
            Map<String, Object> m = new HashMap<>();
            m.put("crop", p.getCrop());
            m.put("variety", p.getVariety());
            m.put("mandi", p.getMandi());
            m.put("state", p.getState());
            m.put("modalPrice", p.getModalPrice() != null ? p.getModalPrice() : p.getPrice());
            m.put("minPrice", p.getMinPrice());
            m.put("maxPrice", p.getMaxPrice());
            m.put("unit", p.getUnit());
            return m;
        }).toList();

        List<Map<String, Object>> listingMaps = listings.stream().map(l -> {
            Map<String, Object> m = new HashMap<>();
            m.put("crop", l.getCrop());
            m.put("variety", l.getVariety());
            m.put("quantityAvailable", l.getQuantityAvailable());
            m.put("askingPrice", l.getAskingPrice());
            m.put("unit", l.getUnit());
            m.put("location", l.getLocation());
            m.put("farmerName", l.getFarmer() != null ? (l.getFarmer().getFirstName() + " " + l.getFarmer().getLastName()) : "Farmer");
            return m;
        }).toList();

        List<Map<String, Object>> shipmentMaps = shipments.stream().map(s -> {
            Map<String, Object> m = new HashMap<>();
            m.put("id", s.getId());
            m.put("referenceNumber", s.getReferenceNumber());
            m.put("status", s.getStatus().name());
            m.put("origin", s.getOrigin());
            m.put("destination", s.getDestination());
            m.put("logisticsPartner", s.getLogisticsPartner());
            return m;
        }).toList();

        Map<String, Object> requestPayload = new HashMap<>();
        requestPayload.put("query", query);
        requestPayload.put("userRole", role);
        requestPayload.put("marketPrices", priceMaps);
        requestPayload.put("listings", listingMaps);
        requestPayload.put("activeShipments", shipmentMaps);

        // 2. Delegate to Python FastAPI microservice
        try {
            Map response = getRestClient().post()
                    .uri(aiServiceUrl + "/api/v1/ai/assistant")
                    .body(requestPayload)
                    .retrieve()
                    .body(Map.class);
            if (response != null && response.containsKey("answer")) {
                return response;
            }
        } catch (Exception e) {
            log.debug("Python AI microservice not reachable on {}, using grounded fallback: {}", aiServiceUrl, e.getMessage());
        }

        // 3. Resilient in-process fallback grounded strictly in DB data
        return buildGroundedFallbackResponse(query, prices, listings, shipments, role);
    }

    private Map<String, Object> buildGroundedFallbackResponse(String query, List<MarketPrice> prices, List<ProduceListing> listings, List<Shipment> shipments, String role) {
        String qLower = query.toLowerCase();
        Map<String, Object> result = new HashMap<>();

        if (qLower.contains("price") || qLower.contains("mandi") || qLower.contains("rate") || qLower.contains("bhav")) {
            List<MarketPrice> matches = prices.stream()
                    .filter(p -> qLower.contains(p.getCrop().toLowerCase()) || (p.getMandi() != null && qLower.contains(p.getMandi().toLowerCase())))
                    .toList();
            if (matches.isEmpty()) matches = prices.stream().limit(3).toList();

            StringBuilder sb = new StringBuilder("Here are prevailing commodity prices retrieved from the official database:\n");
            for (MarketPrice p : matches) {
                sb.append("• **").append(p.getCrop()).append("** at ").append(p.getMandi()).append(", ").append(p.getState())
                        .append(": **₹").append(p.getModalPrice() != null ? p.getModalPrice() : p.getPrice()).append(" / ").append(p.getUnit()).append("**\n");
            }
            result.put("answer", sb.toString().trim());
            result.put("data", matches);
            result.put("source", "Platform AGMARKNET Database");
            return result;
        }

        if (qLower.contains("shipment") || qLower.contains("track") || qLower.contains("delivery") || qLower.contains("order")) {
            StringBuilder sb = new StringBuilder("Active platform logistics records:\n");
            for (Shipment s : shipments) {
                sb.append("• **Shipment #").append(s.getReferenceNumber() != null ? s.getReferenceNumber() : s.getId())
                        .append("**: Status **").append(s.getStatus()).append("** from ").append(s.getOrigin()).append(" to ").append(s.getDestination()).append("\n");
            }
            if (shipments.isEmpty()) sb.append("No active shipments currently on file.");
            result.put("answer", sb.toString().trim());
            result.put("data", shipments);
            result.put("source", "Logistics Database");
            return result;
        }

        result.put("answer", "Welcome to KisanUnnati Nexus. You can query live mandi rates, check active freight shipments, or search produce listings verified on the platform.");
        result.put("data", Collections.emptyMap());
        result.put("source", "KisanUnnati Agricultural Knowledge Base");
        return result;
    }
}

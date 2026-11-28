package com.kisanunnati.api.service.traffic;

/**
 * Provider abstraction for real-time and fallback traffic conditions.
 */
public interface TrafficProvider {
    String getProviderName();
    boolean isConfigured();
    TrafficConditions getTrafficConditions(double startLat, double startLng, double endLat, double endLng);
}

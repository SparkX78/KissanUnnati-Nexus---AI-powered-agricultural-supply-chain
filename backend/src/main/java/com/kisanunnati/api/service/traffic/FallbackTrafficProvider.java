package com.kisanunnati.api.service.traffic;

import org.springframework.stereotype.Component;

import java.time.LocalTime;

/**
 * Deterministic fallback traffic model based on highway class and time-of-day peak congestion.
 * Clearly labeled as estimated and NOT live traffic, fulfilling the engineering requirement.
 */
@Component
public class FallbackTrafficProvider implements TrafficProvider {

    @Override
    public String getProviderName() {
        return "Deterministic Highway Speed Profile (Estimated / Fallback)";
    }

    @Override
    public boolean isConfigured() {
        return true;
    }

    @Override
    public TrafficConditions getTrafficConditions(double startLat, double startLng, double endLat, double endLng) {
        LocalTime now = LocalTime.now();
        boolean isPeakHour = (now.getHour() >= 8 && now.getHour() <= 11) || (now.getHour() >= 17 && now.getHour() <= 20);

        double speedFactor = isPeakHour ? 0.82 : 0.95;
        double delayMinutes = isPeakHour ? 25.0 : 5.0;
        String congestion = isPeakHour ? "MODERATE" : "LOW";

        return TrafficConditions.builder()
                .providerName(getProviderName())
                .isLiveTraffic(false)
                .delayMinutes(delayMinutes)
                .speedFactor(speedFactor)
                .congestionLevel(congestion)
                .summary("Estimated highway speeds based on NHAI corridors. Real-time commercial traffic API is not configured; using deterministic time-of-day corridor model.")
                .build();
    }
}

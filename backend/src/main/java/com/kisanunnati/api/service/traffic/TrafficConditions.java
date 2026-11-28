package com.kisanunnati.api.service.traffic;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class TrafficConditions {
    private String providerName;
    private boolean isLiveTraffic;
    private double delayMinutes;
    private double speedFactor; // 1.0 = normal, 0.7 = 30% slower due to congestion
    private String congestionLevel; // "LOW", "MODERATE", "HEAVY", "NOT_CONFIGURED"
    private String summary;
}

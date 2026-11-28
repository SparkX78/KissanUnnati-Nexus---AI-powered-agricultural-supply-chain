package com.kisanunnati.api.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PriceForecastRequest {
    private String crop;
    private String mandi;
    private String state;
    private Integer horizonDays; // 7, 15, 30, 60
    private Integer daysAhead;
    private Double temperatureAdjustment; // e.g. +5.0%
    private Double rainfallProjection; // e.g. -10.0%
    private Integer transportDifficulty; // 1 to 10

    public Integer getEffectiveHorizon() {
        if (horizonDays != null && horizonDays > 0) return horizonDays;
        if (daysAhead != null && daysAhead > 0) return daysAhead;
        return 15;
    }
}

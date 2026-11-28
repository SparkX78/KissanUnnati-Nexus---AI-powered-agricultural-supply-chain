package com.kisanunnati.api.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;
import java.util.Map;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PriceForecastResponse {
    private String crop;
    private String variety;
    private String mandi;
    private String state;
    private Double currentPrice;
    private Double predictedPrice;
    private Double priceChangePercent;
    private Integer momentumIndex; // 0 to 100
    private Integer riskIndex; // 0 to 100
    private Double confidenceScore; // e.g. 84.5
    private String strategyRecommendation; // "HOLD", "SELL NOW", "MONITOR"
    private String recommendationReason;
    private List<DataPointDTO> historicalSeries;
    private List<DataPointDTO> forecastSeries;
    private Map<String, Double> featureImportance;
    private String forecastNarrative;
    private List<String> bulletPoints;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class DataPointDTO {
        private String date; // YYYY-MM-DD
        private Double price;
        private Double lowerBound;
        private Double upperBound;
        private Boolean isProjected;
    }
}

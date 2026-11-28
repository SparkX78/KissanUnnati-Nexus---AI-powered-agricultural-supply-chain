package com.kisanunnati.api.service;

import com.kisanunnati.api.dto.PriceForecastRequest;
import com.kisanunnati.api.dto.PriceForecastResponse;

public interface PriceForecastingService {
    PriceForecastResponse generateForecast(PriceForecastRequest request);

    default PriceForecastResponse forecastPrice(PriceForecastRequest request) {
        return generateForecast(request);
    }
}

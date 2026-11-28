package com.kisanunnati.api.controller;

import com.kisanunnati.api.dto.MarketPriceDTO;
import com.kisanunnati.api.dto.PriceForecastRequest;
import com.kisanunnati.api.dto.PriceForecastResponse;
import com.kisanunnati.api.service.MarketPriceService;
import com.kisanunnati.api.service.PriceForecastingService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * REST Controller for genuine agricultural market price endpoints (AGMARKNET/data.gov.in)
 * and ML price forecasting.
 */
@RestController
@RequestMapping("/api/v1/market-prices")
@Tag(name = "Market Prices", description = "Genuine agricultural market price and ML forecasting endpoints")
@RequiredArgsConstructor
public class MarketPriceController {

    private final MarketPriceService marketPriceService;
    private final PriceForecastingService priceForecastingService;

    /**
     * Get all market prices.
     */
    @GetMapping
    @Operation(summary = "Get all current agricultural market prices")
    public ResponseEntity<List<MarketPriceDTO>> getAllPrices() {
        return ResponseEntity.ok(marketPriceService.getAllPrices());
    }

    /**
     * Get market price by ID.
     */
    @GetMapping("/{id}")
    @Operation(summary = "Get market price by ID")
    public ResponseEntity<MarketPriceDTO> getPriceById(@PathVariable Long id) {
        return marketPriceService.getPriceById(id)
            .map(ResponseEntity::ok)
            .orElseGet(() -> ResponseEntity.notFound().build());
    }

    /**
     * Get price for a specific crop and variety.
     */
    @GetMapping("/crop/{crop}/variety/{variety}")
    @Operation(summary = "Get price for a specific crop and variety")
    public ResponseEntity<MarketPriceDTO> getPriceByCropAndVariety(
            @PathVariable String crop,
            @PathVariable String variety) {
        return marketPriceService.getPriceByCropAndVariety(crop, variety)
            .map(ResponseEntity::ok)
            .orElseGet(() -> ResponseEntity.notFound().build());
    }

    /**
     * Get all prices for a crop.
     */
    @GetMapping("/crop/{crop}")
    @Operation(summary = "Get all prices for a crop across mandis")
    public ResponseEntity<List<MarketPriceDTO>> getPricesByCrop(@PathVariable String crop) {
        List<MarketPriceDTO> prices = marketPriceService.getPricesByCrop(crop);
        return ResponseEntity.ok(prices);
    }

    /**
     * Search prices by crop.
     */
    @GetMapping("/search")
    @Operation(summary = "Search prices by crop name query")
    public ResponseEntity<List<MarketPriceDTO>> searchPricesByCrop(@RequestParam String crop) {
        List<MarketPriceDTO> prices = marketPriceService.searchPricesByCrop(crop);
        return ResponseEntity.ok(prices);
    }

    /**
     * Get latest prices for a state.
     */
    @GetMapping("/state/{state}")
    @Operation(summary = "Get latest prices for a state")
    public ResponseEntity<List<MarketPriceDTO>> getLatestPricesByState(@PathVariable String state) {
        List<MarketPriceDTO> prices = marketPriceService.getLatestPricesByState(state);
        return ResponseEntity.ok(prices);
    }

    /**
     * Get prices by district.
     */
    @GetMapping("/district/{district}")
    @Operation(summary = "Get latest prices for a district")
    public ResponseEntity<List<MarketPriceDTO>> getPricesByDistrict(@PathVariable String district) {
        List<MarketPriceDTO> prices = marketPriceService.getPricesByDistrict(district);
        return ResponseEntity.ok(prices);
    }

    /**
     * Get prices by crop and state.
     */
    @GetMapping("/crop/{crop}/state/{state}")
    @Operation(summary = "Get prices by crop and state")
    public ResponseEntity<List<MarketPriceDTO>> getPricesByCropAndState(
            @PathVariable String crop,
            @PathVariable String state) {
        List<MarketPriceDTO> prices = marketPriceService.getPricesByCropAndState(crop, state);
        return ResponseEntity.ok(prices);
    }

    /**
     * Get prices by mandi.
     */
    @GetMapping("/mandi/{mandi}")
    @Operation(summary = "Get prices by mandi")
    public ResponseEntity<List<MarketPriceDTO>> getPricesByMandi(@PathVariable String mandi) {
        List<MarketPriceDTO> prices = marketPriceService.getPricesByMandi(mandi);
        return ResponseEntity.ok(prices);
    }

    /**
     * Get list of unique available crops.
     */
    @GetMapping("/crops")
    @Operation(summary = "Get distinct crops tracked in the market database")
    public ResponseEntity<List<String>> getAvailableCrops() {
        return ResponseEntity.ok(marketPriceService.getAvailableCrops());
    }

    /**
     * Get list of unique available states.
     */
    @GetMapping("/states")
    @Operation(summary = "Get distinct states tracked in the market database")
    public ResponseEntity<List<String>> getAvailableStates() {
        return ResponseEntity.ok(marketPriceService.getAvailableStates());
    }

    /**
     * Get historical price trends for a crop.
     */
    @GetMapping("/history/{crop}")
    @Operation(summary = "Get historical prices and trends for a crop")
    public ResponseEntity<List<MarketPriceDTO>> getHistoricalPrices(@PathVariable String crop) {
        return ResponseEntity.ok(marketPriceService.getHistoricalPrices(crop));
    }

    /**
     * Trigger manual sync of external AGMARKNET data.
     */
    @PostMapping("/sync")
    @Operation(summary = "Trigger AGMARKNET / data.gov.in data refresh")
    public ResponseEntity<String> triggerSync() {
        marketPriceService.updatePricesFromSource();
        return ResponseEntity.ok("Market data sync triggered successfully.");
    }

    /**
     * ML Price Forecasting endpoint with multi-day horizon.
     */
    @PostMapping("/forecast")
    @Operation(summary = "Generate ML price forecast for a commodity")
    public ResponseEntity<PriceForecastResponse> getPriceForecast(
            @Valid @RequestBody(required = false) PriceForecastRequest request) {
        if (request == null) {
            request = PriceForecastRequest.builder().crop("Onion").horizonDays(15).build();
        }
        PriceForecastResponse forecast = priceForecastingService.generateForecast(request);
        return ResponseEntity.ok(forecast);
    }

    /**
     * Get commodity price forecast via query parameters.
     */
    @GetMapping("/forecast")
    @Operation(summary = "Get commodity price forecast via query parameters")
    public ResponseEntity<PriceForecastResponse> getForecastByQueryParams(
            @RequestParam(defaultValue = "Onion") String crop,
            @RequestParam(defaultValue = "15") Integer horizonDays,
            @RequestParam(defaultValue = "5.0") Double temperatureAdjustment,
            @RequestParam(defaultValue = "-10.0") Double rainfallProjection,
            @RequestParam(defaultValue = "4") Integer transportDifficulty) {
        PriceForecastRequest request = PriceForecastRequest.builder()
                .crop(crop)
                .horizonDays(horizonDays)
                .temperatureAdjustment(temperatureAdjustment)
                .rainfallProjection(rainfallProjection)
                .transportDifficulty(transportDifficulty)
                .build();
        return ResponseEntity.ok(priceForecastingService.generateForecast(request));
    }

    /**
     * Quick price forecast by crop name.
     */
    @GetMapping("/forecast/{crop}")
    @Operation(summary = "Quick price forecast by crop name")
    public ResponseEntity<PriceForecastResponse> getQuickForecast(
            @PathVariable String crop,
            @RequestParam(defaultValue = "7") int days) {
        PriceForecastRequest request = PriceForecastRequest.builder()
                .crop(crop)
                .daysAhead(days)
                .build();
        PriceForecastResponse forecast = priceForecastingService.forecastPrice(request);
        return ResponseEntity.ok(forecast);
    }
}

package com.kisanunnati.api.service;

import com.kisanunnati.api.dto.MarketPriceDTO;

import java.util.List;
import java.util.Optional;

/**
 * Service interface for genuine agricultural market price operations.
 */
public interface MarketPriceService {

    Optional<MarketPriceDTO> getPriceById(Long id);

    Optional<MarketPriceDTO> getPriceByCropAndVariety(String crop, String variety);

    List<MarketPriceDTO> getAllPrices();

    List<MarketPriceDTO> getPricesByCrop(String crop);

    List<MarketPriceDTO> getLatestPricesByState(String state);

    List<MarketPriceDTO> getPricesByCropAndState(String crop, String state);

    List<MarketPriceDTO> getPricesByDistrict(String district);

    List<MarketPriceDTO> searchPricesByCrop(String crop);

    List<MarketPriceDTO> getPricesByMandi(String mandi);

    List<String> getAvailableCrops();

    List<String> getAvailableStates();

    List<MarketPriceDTO> getHistoricalPrices(String crop);

    MarketPriceDTO savePrice(MarketPriceDTO priceDTO);

    void deletePrice(Long id);

    void updatePricesFromSource();

    void ingestAgmarknetPrices(List<MarketPriceDTO> records);
}

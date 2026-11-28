package com.kisanunnati.api;

import com.kisanunnati.api.dto.MarketPriceDTO;
import com.kisanunnati.api.entity.MarketPrice;
import com.kisanunnati.api.repository.MarketPriceRepository;
import com.kisanunnati.api.service.impl.MarketPriceServiceImpl;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class MarketPriceServiceTest {

    @Mock
    private MarketPriceRepository repository;

    @InjectMocks
    private MarketPriceServiceImpl service;

    @Test
    @DisplayName("Retrieve prices by crop should map all fields correctly")
    void testGetPricesByCrop() {
        MarketPrice price = MarketPrice.builder()
                .id(1L)
                .crop("Wheat")
                .variety("Sharbati")
                .price(new BigDecimal("2650.00"))
                .modalPrice(new BigDecimal("2650.00"))
                .minPrice(new BigDecimal("2480.00"))
                .maxPrice(new BigDecimal("2800.00"))
                .mandi("Azadpur")
                .district("North Delhi")
                .state("Delhi")
                .unit("quintal")
                .source("AGMARKNET")
                .arrivalDate(LocalDate.now())
                .build();

        when(repository.findByCrop("Wheat")).thenReturn(List.of(price));

        List<MarketPriceDTO> results = service.getPricesByCrop("Wheat");

        assertNotNull(results);
        assertEquals(1, results.size());
        assertEquals("Wheat", results.get(0).getCrop());
        assertEquals(new BigDecimal("2650.00"), results.get(0).getModalPrice());
        assertEquals("AGMARKNET", results.get(0).getSource());
    }

    @Test
    @DisplayName("District query should return market rates for that district")
    void testGetPricesByDistrict() {
        MarketPrice price = MarketPrice.builder()
                .id(2L)
                .crop("Tomato")
                .district("Nashik")
                .mandi("Nashik APMC")
                .price(new BigDecimal("1720.00"))
                .build();

        when(repository.findByDistrict("Nashik")).thenReturn(List.of(price));

        List<MarketPriceDTO> results = service.getPricesByDistrict("Nashik");

        assertEquals(1, results.size());
        assertEquals("Nashik APMC", results.get(0).getMandi());
    }
}

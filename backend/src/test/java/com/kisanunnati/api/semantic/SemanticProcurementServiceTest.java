package com.kisanunnati.api.semantic;

import com.kisanunnati.api.dto.SemanticProcurementRequest;
import com.kisanunnati.api.entity.ProduceListing;
import com.kisanunnati.api.entity.User;
import com.kisanunnati.api.repository.ProduceListingRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.jdbc.core.JdbcOperations;
import org.springframework.test.util.ReflectionTestUtils;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class SemanticProcurementServiceTest {
    @Mock SemanticQueryInterpreter interpreter;
    @Mock EmbeddingProvider embeddings;
    @Mock ProduceListingRepository listings;
    @Mock JdbcOperations jdbc;
    @InjectMocks SemanticProcurementService service;

    @BeforeEach void configure() {
        ReflectionTestUtils.setField(service, "enabled", true);
        ReflectionTestUtils.setField(service, "dimensions", 384);
        ReflectionTestUtils.setField(service, "semanticWeight", .4);
        ReflectionTestUtils.setField(service, "quantityWeight", .2);
        ReflectionTestUtils.setField(service, "priceWeight", .2);
        ReflectionTestUtils.setField(service, "qualityWeight", .1);
        ReflectionTestUtils.setField(service, "locationWeight", .1);
        ReflectionTestUtils.setField(service, "availabilityWeight", .05);
        lenient().when(interpreter.interpret(anyString())).thenReturn(new SemanticQueryInterpreter.Requirements("rice", new BigDecimal("10"), "quintal", new BigDecimal("2500"), "GRADE_A", "Delhi", null, false));
        lenient().when(embeddings.embed(anyString())).thenReturn(java.util.Collections.nCopies(384, .001));
        lenient().when(embeddings.modelId()).thenReturn("test-real-provider-model");
        lenient().when(jdbc.queryForList(anyString(), any(Object[].class))).thenReturn(List.of(Map.of("id", 1L, "similarity", .88d)));
    }

    @Test void returnsVectorSimilarityAndHybridExplanation() {
        when(listings.findAllById(anyCollection())).thenReturn(List.of(listing("Rice", "Delhi", "quintal", 20, 2000, true)));
        var result = service.search(request()).getResults().get(0);
        assertEquals(.88, result.getSemanticSimilarity());
        assertTrue(result.getMatchScore() > 0 && result.getMatchScore() <= 100);
        assertTrue(result.getReasons().stream().anyMatch(r -> r.contains("cosine similarity")));
        assertEquals("test-real-provider-model", service.search(request()).getEmbeddingModel());
    }

    @Test void excludesIncompatibleCommodityEvenWhenVectorIsSimilar() {
        when(listings.findAllById(anyCollection())).thenReturn(List.of(listing("Wheat", "Delhi", "quintal", 20, 2000, true)));
        assertTrue(service.search(request()).getResults().isEmpty());
    }

    @Test void excludesInsufficientQuantityWrongLocationGradeAndOrganicMismatch() {
        when(interpreter.interpret(anyString())).thenReturn(new SemanticQueryInterpreter.Requirements("rice", new BigDecimal("100"), "quintal", null, "GRADE_A", "Delhi", null, true));
        when(listings.findAllById(anyCollection())).thenReturn(List.of(
                listing("Rice", "Delhi", "quintal", 20, 2000, true),
                listing("Rice", "Mumbai", "quintal", 200, 2000, true),
                listing("Rice", "Delhi", "kg", 200, 2000, true),
                listing("Rice", "Delhi", "quintal", 200, 2000, false),
                listing("Rice", "Delhi", "quintal", 200, 2000, true, ProduceListing.QualityGrade.GRADE_B),
                listing("Rice", "Delhi", "quintal", 200, 2000, true, ProduceListing.QualityGrade.GRADE_A, ProduceListing.ListingStatus.SOLD)));
        assertTrue(service.search(request()).getResults().isEmpty());
    }

    @Test void emptyVectorIndexReturnsNoMatches() {
        when(jdbc.queryForList(anyString(), any(Object[].class))).thenReturn(List.of());
        when(listings.findAllById(anyCollection())).thenReturn(List.of());
        assertTrue(service.search(request()).getResults().isEmpty());
    }

    @Test void providerFailurePropagatesAndDoesNotUseKeywordFallback() {
        when(embeddings.embed(anyString())).thenThrow(new SemanticUnavailableException("provider down"));
        assertThrows(SemanticUnavailableException.class, () -> service.search(request()));
        verifyNoInteractions(jdbc, listings);
    }

    @Test void queryUnderstandingFailurePropagatesWithoutFallback() {
        when(interpreter.interpret(anyString())).thenThrow(new SemanticUnavailableException("chat model unavailable"));
        assertThrows(SemanticUnavailableException.class, () -> service.search(request()));
        verifyNoInteractions(embeddings, jdbc, listings);
    }

    private SemanticProcurementRequest request() {
        SemanticProcurementRequest r = new SemanticProcurementRequest(); r.setQuery("affordable freshly harvested rice near Delhi"); return r;
    }

    private ProduceListing listing(String crop, String location, String unit, int quantity, int price, boolean organic) {
        return listing(crop, location, unit, quantity, price, organic, ProduceListing.QualityGrade.GRADE_A, ProduceListing.ListingStatus.AVAILABLE);
    }
    private ProduceListing listing(String crop, String location, String unit, int quantity, int price, boolean organic, ProduceListing.QualityGrade quality) {
        return listing(crop, location, unit, quantity, price, organic, quality, ProduceListing.ListingStatus.AVAILABLE);
    }
    private ProduceListing listing(String crop, String location, String unit, int quantity, int price, boolean organic, ProduceListing.QualityGrade quality, ProduceListing.ListingStatus status) {
        User farmer = User.builder().id(7L).firstName("Asha").lastName("Devi").build();
        return ProduceListing.builder().id(1L).farmer(farmer).crop(crop).category(ProduceListing.ProduceCategory.GRAIN)
                .quantityAvailable(BigDecimal.valueOf(quantity)).unit(unit).askingPrice(BigDecimal.valueOf(price))
                .quality(quality).harvestDate(LocalDate.now().minusDays(1))
                .availableFrom(LocalDate.now().minusDays(1)).expiresAt(null).location(location).certifiedOrganic(organic)
                .status(status).build();
    }
}

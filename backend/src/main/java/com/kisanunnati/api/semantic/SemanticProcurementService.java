package com.kisanunnati.api.semantic;

import com.kisanunnati.api.dto.SemanticProcurementRequest;
import com.kisanunnati.api.dto.SemanticProcurementResponse;
import com.kisanunnati.api.dto.SupplierMatchResult;
import com.kisanunnati.api.entity.ProduceListing;
import com.kisanunnati.api.repository.ProduceListingRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.dao.DataAccessException;
import org.springframework.jdbc.core.JdbcOperations;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.*;
import java.util.stream.Collectors;

@Service
public class SemanticProcurementService {
    private final SemanticQueryInterpreter interpreter;
    private final EmbeddingProvider embeddings;
    private final ProduceListingRepository listings;
    private final JdbcOperations jdbc;
    @Value("${app.semantic.enabled:false}") private boolean enabled;
    @Value("${app.semantic.embedding-dimensions:384}") private int dimensions;
    @Value("${app.semantic.weights.semantic:0.35}") private double semanticWeight;
    @Value("${app.semantic.weights.quantity:0.20}") private double quantityWeight;
    @Value("${app.semantic.weights.price:0.20}") private double priceWeight;
    @Value("${app.semantic.weights.quality:0.10}") private double qualityWeight;
    @Value("${app.semantic.weights.location:0.10}") private double locationWeight;
    @Value("${app.semantic.weights.availability:0.05}") private double availabilityWeight;

    public SemanticProcurementService(SemanticQueryInterpreter interpreter, EmbeddingProvider embeddings,
                                      ProduceListingRepository listings, JdbcOperations jdbc) {
        this.interpreter = interpreter; this.embeddings = embeddings; this.listings = listings; this.jdbc = jdbc;
    }

    @Transactional(readOnly = true)
    public SemanticProcurementResponse search(SemanticProcurementRequest request) {
        if (!enabled) throw new SemanticUnavailableException("Semantic procurement is disabled. Configure a real embedding provider and PostgreSQL pgvector first.");
        var extracted = interpreter.interpret(request.getQuery());
        String commodity = first(request.getCommodity(), extracted.commodity());
        BigDecimal quantity = request.getRequiredQuantity() != null ? request.getRequiredQuantity() : extracted.requiredQuantity();
        String unit = first(request.getUnit(), extracted.unit());
        BigDecimal budget = request.getMaxBudgetPrice() != null ? request.getMaxBudgetPrice() : extracted.maxBudgetPrice();
        String grade = first(request.getQualityGrade(), extracted.qualityGrade());
        String location = first(request.getPreferredLocation(), extracted.preferredLocation());
        LocalDate needBy = extracted.needByDate();
        if (quantity != null && quantity.signum() <= 0) throw new IllegalArgumentException("Required quantity must be greater than zero.");
        if (budget != null && budget.signum() <= 0) throw new IllegalArgumentException("Maximum price must be greater than zero.");
        if (grade != null && !Set.of("GRADE_A", "GRADE_B", "GRADE_C").contains(grade.trim().toUpperCase(Locale.ROOT).replace(' ', '_'))) throw new IllegalArgumentException("Quality grade must be Grade A, B, or C.");

        String embeddingText = "Buyer request: " + request.getQuery() + ". Structured requirements: commodity=" + commodity
                + ", quantity=" + quantity + " " + unit + ", budget per unit=" + budget + ", quality=" + grade
                + ", location=" + location + ", organic=" + extracted.organicRequired();
        List<Double> vector = embeddings.embed(embeddingText);
        if (vector.size() != dimensions) throw new SemanticUnavailableException("Query embedding dimensions do not match database schema.");
        String vectorText = vector.stream().map(v -> String.format(Locale.ROOT, "%.9f", v)).collect(Collectors.joining(",", "[", "]"));
        List<Map<String, Object>> candidates;
        try {
            StringBuilder sql = new StringBuilder("""
                SELECT p.id, 1 - (e.embedding <=> ?::vector) AS similarity
                FROM produce_listings p JOIN listing_embeddings e ON e.listing_id=p.id
                WHERE e.model_id=? AND e.dimensions=? AND p.status IN ('AVAILABLE','OFFER_RECEIVED')
                  AND (p.expires_at IS NULL OR p.expires_at > CURRENT_TIMESTAMP)
                  AND p.available_from <= CURRENT_DATE
                  AND (LOWER(TRIM(p.crop))=LOWER(TRIM(?)) OR LOWER(TRIM(CONCAT(p.crop, ' ', COALESCE(p.variety,''))))=LOWER(TRIM(?)) OR LOWER(TRIM(COALESCE(p.variety,'')))=LOWER(TRIM(?)))
                """);
            List<Object> sqlArgs = new ArrayList<>(List.of(vectorText, embeddings.modelId(), dimensions, commodity, commodity, commodity));
            if (quantity != null) { sql.append(" AND p.quantity_available >= ?"); sqlArgs.add(quantity); }
            if (quantity != null && unit != null) {
                // Treat common singular/plural unit labels ("quintal" and "quintals") as equivalent.
                sql.append(" AND regexp_replace(LOWER(TRIM(p.unit)), 's$', '')=regexp_replace(LOWER(TRIM(?)), 's$', '')");
                sqlArgs.add(unit);
            }
            if (grade != null) { sql.append(" AND p.quality=CAST(? AS VARCHAR)"); sqlArgs.add(grade.trim().toUpperCase(Locale.ROOT).replace(' ', '_')); }
            if (location != null) { sql.append(" AND p.location ILIKE ?"); sqlArgs.add("%" + location + "%"); }
            if (extracted.organicRequired()) sql.append(" AND p.certified_organic=TRUE");
            if (needBy != null) { sql.append(" AND p.available_from <= ?"); sqlArgs.add(needBy); }
            sql.append(" ORDER BY e.embedding <=> ?::vector LIMIT 150");
            sqlArgs.add(vectorText);
            candidates = jdbc.queryForList(sql.toString(), sqlArgs.toArray());
        } catch (DataAccessException e) {
            throw new SemanticUnavailableException("Vector retrieval is unavailable. Confirm PostgreSQL, pgvector, and migration V3 are installed.", e);
        }

        Map<Long, Double> similarityById = new HashMap<>();
        for (Map<String, Object> row : candidates) similarityById.put(((Number) row.get("id")).longValue(), ((Number) row.get("similarity")).doubleValue());
        List<ProduceListing> found = listings.findAllById(similarityById.keySet());
        List<SupplierMatchResult> results = found.stream()
                .filter(p -> hardConstraints(p, commodity, quantity, unit, grade, location, needBy, extracted.organicRequired()))
                .map(p -> rank(p, similarityById.getOrDefault(p.getId(), 0.0), quantity, budget, grade, location, needBy))
                .sorted(Comparator.comparingDouble(SupplierMatchResult::getMatchScore).reversed())
                .toList();
        return SemanticProcurementResponse.builder()
                .requirements(SemanticProcurementResponse.Requirements.builder().commodity(commodity).requiredQuantity(quantity).unit(unit)
                        .maxBudgetPrice(budget).qualityGrade(grade).preferredLocation(location).needByDate(needBy == null ? null : needBy.toString())
                        .organicRequired(extracted.organicRequired()).build())
                .embeddingModel(embeddings.modelId()).embeddingDimensions(dimensions).similarityMetric("cosine similarity (1 - pgvector cosine distance)")
                .scoreMeaning("Hybrid ranking score from 0 to 100; cosine similarity is shown separately. Neither score is a probability of successful procurement.")
                .results(results).build();
    }

    private boolean hardConstraints(ProduceListing p, String commodity, BigDecimal quantity, String unit, String grade, String location, LocalDate needBy, boolean organic) {
        if (p.getStatus() != ProduceListing.ListingStatus.AVAILABLE && p.getStatus() != ProduceListing.ListingStatus.OFFER_RECEIVED) return false;
        String normalizedCommodity = normalize(commodity);
        if (!normalize(p.getCrop()).equals(normalizedCommodity)
                && !normalize(p.getCrop() + " " + (p.getVariety() == null ? "" : p.getVariety())).equals(normalizedCommodity)
                && !normalize(p.getVariety()).equals(normalizedCommodity)) return false;
        if (quantity != null && (p.getQuantityAvailable().compareTo(quantity) < 0 || (unit != null && !normalizeUnit(p.getUnit()).equals(normalizeUnit(unit))))) return false;
        if (grade != null && !normalize(p.getQuality().name()).equals(normalize(grade))) return false;
        if (location != null && (p.getLocation() == null || !(normalize(p.getLocation()).contains(normalize(location)) || normalize(location).contains(normalize(p.getLocation()))))) return false;
        if (needBy != null && p.getAvailableFrom().isAfter(needBy)) return false;
        if (organic && !p.isCertifiedOrganic()) return false;
        return p.getAvailableFrom() == null || !p.getAvailableFrom().isAfter(LocalDate.now());
    }

    private SupplierMatchResult rank(ProduceListing p, double similarity, BigDecimal quantity, BigDecimal budget, String grade, String location, LocalDate needBy) {
        double sem = Math.max(0, Math.min(1, similarity));
        double qty = quantity == null ? 1 : Math.min(1, p.getQuantityAvailable().divide(quantity, 4, RoundingMode.HALF_UP).doubleValue());
        double price = budget == null || budget.signum() <= 0 ? 1 : Math.max(0, Math.min(1, budget.divide(p.getAskingPrice(), 4, RoundingMode.HALF_UP).doubleValue()));
        double quality = grade == null ? (p.getQuality().name().equals("GRADE_A") ? 1 : 0.8) : 1;
        double loc = location == null ? 1 : 1;
        double availability = needBy == null ? Math.max(0.5, 1.0 - Math.max(0, java.time.temporal.ChronoUnit.DAYS.between(p.getHarvestDate(), LocalDate.now())) / 180.0) : 1.0;
        double weightSum = semanticWeight + quantityWeight + priceWeight + qualityWeight + locationWeight + availabilityWeight;
        double score = 100 * (semanticWeight * sem + quantityWeight * qty + priceWeight * price + qualityWeight * quality + locationWeight * loc + availabilityWeight * availability) / weightSum;
        List<String> reasons = new ArrayList<>();
        reasons.add(String.format(Locale.ROOT, "Semantic description similarity: %.1f%% (cosine similarity)", sem * 100));
        if (quantity != null) reasons.add("Available quantity meets the requested amount: " + p.getQuantityAvailable() + " " + p.getUnit());
        if (budget != null) reasons.add(p.getAskingPrice().compareTo(budget) <= 0 ? "Asking price is within the preferred budget." : "Asking price exceeds the preferred budget; shown as a lower price-fit score.");
        if (grade != null) reasons.add("Matches requested quality grade " + p.getQuality().name());
        if (location != null) reasons.add("Supplier location matches requested area: " + p.getLocation());
        reasons.add(needBy == null ? "Availability and harvest freshness were considered." : "Available before the requested date.");
        if (p.isCertifiedOrganic()) reasons.add("Listing is marked certified organic.");
        String farmer = (p.getFarmer().getFirstName() == null ? "" : p.getFarmer().getFirstName()) + " " + (p.getFarmer().getLastName() == null ? "" : p.getFarmer().getLastName());
        return SupplierMatchResult.builder().listingId(p.getId()).farmerId(p.getFarmer().getId())
                .farmerName(farmer.isBlank() ? "Verified Farmer" : farmer.trim()).crop(p.getCrop()).variety(p.getVariety())
                .quality(p.getQuality().name()).askingPrice(p.getAskingPrice()).quantityAvailable(p.getQuantityAvailable())
                .unit(p.getUnit()).location(p.getLocation()).description(p.getDescription()).harvestDate(p.getHarvestDate())
                .availableFrom(p.getAvailableFrom()).certifiedOrganic(p.isCertifiedOrganic()).semanticSimilarity(Math.round(sem * 10000.0) / 10000.0)
                .matchScore(Math.round(score * 10.0) / 10.0).rankMethod("PGVECTOR_COSINE_PLUS_CONFIGURED_HYBRID_WEIGHTS")
                .reasons(reasons).constraintsSatisfied(Map.of("commodityMatch", true, "quantitySatisfied", quantity == null || qty >= 1,
                        "qualityMatch", true, "locationMatch", true, "organicMatch", true)).build();
    }
    private static String first(String preferred, String fallback) { return preferred == null || preferred.isBlank() ? fallback : preferred.trim(); }
    private static String normalize(String value) { return value == null ? "" : value.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]", ""); }
    private static String normalizeUnit(String value) {
        String normalized = normalize(value);
        return normalized.endsWith("s") ? normalized.substring(0, normalized.length() - 1) : normalized;
    }
}

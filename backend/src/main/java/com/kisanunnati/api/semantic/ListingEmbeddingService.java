package com.kisanunnati.api.semantic;

import com.kisanunnati.api.entity.ProduceListing;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.jdbc.core.JdbcOperations;
import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.HexFormat;
import java.util.stream.Collectors;
import java.util.List;
import java.util.ArrayList;
import org.springframework.data.domain.PageRequest;
import com.kisanunnati.api.repository.ProduceListingRepository;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;

@Service
@Slf4j
public class ListingEmbeddingService implements ApplicationRunner {
    private final EmbeddingProvider provider;
    private final JdbcOperations jdbc;
    private final ProduceListingRepository listings;
    @Value("${app.semantic.enabled:false}") private boolean enabled;
    @Value("${app.semantic.embedding-dimensions:384}") private int schemaDimensions;

    public ListingEmbeddingService(EmbeddingProvider provider, JdbcOperations jdbc, ProduceListingRepository listings) {
        this.provider = provider; this.jdbc = jdbc; this.listings = listings;
    }

    public void index(ProduceListing listing) {
        indexBatch(List.of(listing));
    }

    public void indexBatch(List<ProduceListing> items) {
        if (!enabled) return;
        if (provider.dimensions() != schemaDimensions) throw new SemanticUnavailableException("Embedding dimensions do not match the pgvector migration (384). Apply a matching migration before changing SEMANTIC_EMBEDDING_DIMENSIONS.");
        List<String> contents = items.stream().map(ListingEmbeddingService::content).toList();
        List<List<Double>> vectors = provider.embedBatch(contents);
        if (vectors.size() != items.size()) throw new SemanticUnavailableException("Embedding provider returned an incomplete batch.");
        List<Object[]> args = new ArrayList<>();
        for (int i = 0; i < items.size(); i++) {
            if (vectors.get(i).size() != schemaDimensions) throw new SemanticUnavailableException("Embedding batch contains a vector with dimensions different from the pgvector schema.");
            String vectorText = vectors.get(i).stream().map(v -> String.format(java.util.Locale.ROOT, "%.9f", v)).collect(Collectors.joining(",", "[", "]"));
            args.add(new Object[]{items.get(i).getId(), provider.modelId(), provider.dimensions(), sha256(contents.get(i)), vectorText});
        }
        jdbc.batchUpdate("""
                INSERT INTO listing_embeddings(listing_id, model_id, dimensions, content_hash, embedding, updated_at)
                VALUES (?, ?, ?, ?, ?::vector, CURRENT_TIMESTAMP)
                ON CONFLICT(listing_id) DO UPDATE SET model_id=EXCLUDED.model_id, dimensions=EXCLUDED.dimensions,
                  content_hash=EXCLUDED.content_hash, embedding=EXCLUDED.embedding, updated_at=CURRENT_TIMESTAMP
                """, args);
    }

    /** Re-embeds listings with missing/stale-model vectors in provider batches at startup. */
    @Override public void run(ApplicationArguments args) {
        if (!enabled) return;
        try {
            List<Long> ids = jdbc.queryForList("""
                SELECT p.id FROM produce_listings p LEFT JOIN listing_embeddings e ON e.listing_id=p.id
                WHERE p.status IN ('AVAILABLE','OFFER_RECEIVED') AND (p.expires_at IS NULL OR p.expires_at > CURRENT_TIMESTAMP)
                  AND p.available_from <= CURRENT_DATE AND (e.listing_id IS NULL OR e.model_id <> ? OR e.dimensions <> ?)
                ORDER BY p.id
                """, Long.class, provider.modelId(), schemaDimensions);
            for (int i = 0; i < ids.size(); i += 32) {
                List<Long> batchIds = ids.subList(i, Math.min(i + 32, ids.size()));
                indexBatch(listings.findAllById(batchIds).stream().toList());
            }
            log.info("Semantic listing embeddings ready; indexed {} missing or stale listings", ids.size());
        } catch (Exception ex) {
            log.warn("Semantic listing embedding backfill did not complete; semantic search will only return listings with current embeddings. Cause: {}", ex.getMessage());
        }
    }

    public static String content(ProduceListing p) {
        return String.join(". ", p.getCrop(), safe(p.getVariety()), p.getCategory().name(), safe(p.getDescription()),
                p.getQuality().name(), p.isCertifiedOrganic() ? "certified organic" : "not certified organic",
                "Available quantity " + p.getQuantityAvailable() + " " + p.getUnit(),
                "Price " + p.getAskingPrice() + " rupees per " + p.getUnit(), "Harvested " + p.getHarvestDate(),
                "Available from " + p.getAvailableFrom(), "Location " + safe(p.getLocation()));
    }
    private static String safe(String s) { return s == null ? "" : s; }
    private static String sha256(String text) {
        try { return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(text.getBytes(StandardCharsets.UTF_8))); }
        catch (Exception e) { throw new IllegalStateException(e); }
    }
}

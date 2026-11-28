package com.kisanunnati.api.semantic;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.util.List;
import java.util.Map;
import java.util.Comparator;

/** OpenAI-compatible /embeddings adapter; no keyword or synthetic-vector fallback exists. */
@Component
public class OpenAiCompatibleEmbeddingProvider implements EmbeddingProvider {
    private final RestClient.Builder builder;
    @Value("${app.semantic.api-base-url:http://ollama:11434/v1}") private String baseUrl;
    @Value("${app.semantic.api-key:ollama-local}") private String apiKey;
    @Value("${app.semantic.embedding-model:all-minilm}") private String model;
    @Value("${app.semantic.embedding-dimensions:384}") private int dimensions;
    @Value("${app.semantic.enabled:false}") private boolean enabled;

    public OpenAiCompatibleEmbeddingProvider(RestClient.Builder builder) { this.builder = builder; }

    @Override public List<Double> embed(String text) {
        return embedBatch(List.of(text)).get(0);
    }
    @Override public List<List<Double>> embedBatch(List<String> texts) {
        if (!enabled || apiKey.isBlank()) throw new SemanticUnavailableException("Embedding provider is not configured. Set SEMANTIC_ENABLED=true and SEMANTIC_API_KEY.");
        try {
            Map<?, ?> response = builder.clone().baseUrl(baseUrl).defaultHeader("Authorization", "Bearer " + apiKey).build()
                    .post().uri("/embeddings").contentType(MediaType.APPLICATION_JSON)
                    .body(Map.of("model", model, "input", texts, "dimensions", dimensions))
                    .retrieve().body(Map.class);
            List<?> data = (List<?>) response.get("data");
            List<List<Double>> result = data.stream().map(row -> (Map<?, ?>) row).sorted(Comparator.comparingInt(row -> ((Number) row.get("index")).intValue()))
                    .map(row -> ((List<?>) row.get("embedding")).stream().map(v -> ((Number) v).doubleValue()).toList()).toList();
            if (result.size() != texts.size() || result.stream().anyMatch(v -> v.size() != dimensions)) throw new SemanticUnavailableException("Embedding model returned an unexpected number of vectors or dimensions.");
            return result;
        } catch (SemanticUnavailableException e) { throw e; }
        catch (Exception e) { throw new SemanticUnavailableException("Embedding generation failed. Check provider availability, model name, and API settings.", e); }
    }
    @Override public String modelId() { return model; }
    @Override public int dimensions() { return dimensions; }
}

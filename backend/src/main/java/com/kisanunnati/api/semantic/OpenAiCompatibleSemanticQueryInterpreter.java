package com.kisanunnati.api.semantic;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.util.List;
import java.util.Map;

/** OpenAI-compatible structured query extraction; errors are explicit and never use keyword fallback. */
@Component
public class OpenAiCompatibleSemanticQueryInterpreter implements SemanticQueryInterpreter {
    private final RestClient.Builder restClientBuilder;
    private final ObjectMapper objectMapper;

    @Value("${app.semantic.api-base-url:http://ollama:11434/v1}") private String baseUrl;
    @Value("${app.semantic.api-key:ollama-local}") private String apiKey;
    @Value("${app.semantic.chat-model:qwen2.5:0.5b-instruct}") private String chatModel;
    @Value("${app.semantic.enabled:false}") private boolean enabled;

    public OpenAiCompatibleSemanticQueryInterpreter(RestClient.Builder restClientBuilder, ObjectMapper objectMapper) {
        this.restClientBuilder = restClientBuilder; this.objectMapper = objectMapper;
    }

    @Override public Requirements interpret(String query) {
        if (!enabled || apiKey.isBlank()) throw new SemanticUnavailableException("Semantic procurement is not configured. Set SEMANTIC_ENABLED=true and a valid SEMANTIC_API_KEY.");
        String prompt = "Extract procurement requirements from the buyer query. Return ONLY JSON with fields commodity (string or null), requiredQuantity (number or null), unit (string or null), maxBudgetPrice (number per unit or null), qualityGrade (GRADE_A/GRADE_B/GRADE_C or null), preferredLocation (string or null), needByDate (YYYY-MM-DD or null), organicRequired (boolean). Never invent missing values; organicRequired is true only when explicitly requested. Query: " + query;
        try {
            Map<?, ?> response = restClientBuilder.clone().baseUrl(baseUrl).defaultHeader("Authorization", "Bearer " + apiKey).build()
                    .post().uri("/chat/completions").contentType(MediaType.APPLICATION_JSON)
                    .body(Map.of("model", chatModel, "temperature", 0,
                            "messages", List.of(Map.of("role", "system", "content", "You extract structured procurement constraints. Output valid JSON only."), Map.of("role", "user", "content", prompt))))
                    .retrieve().body(Map.class);
            List<?> choices = (List<?>) response.get("choices");
            Map<?, ?> choice = (Map<?, ?>) choices.get(0);
            Map<?, ?> message = (Map<?, ?>) choice.get("message");
            String content = String.valueOf(message.get("content")).trim().replaceAll("^```(?:json)?\\s*|\\s*```$", "");
            Requirements result = objectMapper.readValue(content, Requirements.class);
            if (result.commodity() == null || result.commodity().isBlank()) throw new IllegalArgumentException("Could not identify a commodity. Add the crop name to your request.");
            if (result.requiredQuantity() != null && result.requiredQuantity().signum() <= 0) throw new IllegalArgumentException("Requested quantity must be greater than zero.");
            return result;
        } catch (SemanticUnavailableException | IllegalArgumentException e) { throw e; }
        catch (Exception e) { throw new SemanticUnavailableException("Query understanding failed. Please retry when the configured semantic model is available.", e); }
    }
}

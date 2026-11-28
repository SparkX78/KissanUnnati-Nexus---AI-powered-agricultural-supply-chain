package com.kisanunnati.api.semantic;

import java.util.List;
import java.util.ArrayList;

/** Produces real dense vectors from a configured embedding model. */
public interface EmbeddingProvider {
    List<Double> embed(String text);
    default List<List<Double>> embedBatch(List<String> texts) {
        List<List<Double>> results = new ArrayList<>();
        for (String text : texts) results.add(embed(text));
        return results;
    }
    String modelId();
    int dimensions();
}

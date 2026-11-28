package com.kisanunnati.api.dto;

import lombok.Builder;
import lombok.Getter;
import java.math.BigDecimal;
import java.util.List;

@Getter @Builder
public class SemanticProcurementResponse {
    private final Requirements requirements;
    private final String embeddingModel;
    private final int embeddingDimensions;
    private final String similarityMetric;
    private final String scoreMeaning;
    private final List<SupplierMatchResult> results;
    @Getter @Builder public static class Requirements {
        private final String commodity;
        private final BigDecimal requiredQuantity;
        private final String unit;
        private final BigDecimal maxBudgetPrice;
        private final String qualityGrade;
        private final String preferredLocation;
        private final String needByDate;
        private final boolean organicRequired;
    }
}

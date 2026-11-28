package com.kisanunnati.api.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Getter;
import lombok.Setter;

@Getter @Setter
public class SemanticProcurementRequest {
    @NotBlank(message = "Describe the produce you need")
    private String query;
    private String commodity;
    private java.math.BigDecimal requiredQuantity;
    private String unit;
    private java.math.BigDecimal maxBudgetPrice;
    private String qualityGrade;
    private String preferredLocation;
}

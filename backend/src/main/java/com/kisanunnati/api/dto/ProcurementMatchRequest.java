package com.kisanunnati.api.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDate;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ProcurementMatchRequest {

    @NotBlank(message = "Commodity name is required")
    private String commodity;

    @NotNull(message = "Required quantity is required")
    @DecimalMin(value = "0.01", message = "Quantity must be greater than 0")
    private BigDecimal requiredQuantity;

    private BigDecimal maxBudgetPrice;

    private String preferredLocation;

    private String qualityGrade; // GRADE_A, GRADE_B, GRADE_C

    private LocalDate needByDate;

    private String description;
}

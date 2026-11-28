package com.kisanunnati.api.semantic;

import java.math.BigDecimal;
import java.time.LocalDate;

/** Provider boundary for natural-language procurement requirement extraction. */
public interface SemanticQueryInterpreter {
    Requirements interpret(String query);

    record Requirements(String commodity, BigDecimal requiredQuantity, String unit, BigDecimal maxBudgetPrice,
                        String qualityGrade, String preferredLocation, LocalDate needByDate, boolean organicRequired) {}
}

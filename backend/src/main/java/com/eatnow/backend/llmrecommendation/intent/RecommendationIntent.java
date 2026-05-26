package com.eatnow.backend.llmrecommendation.intent;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.util.LinkedHashSet;
import java.util.Set;

@Data
@Builder(toBuilder = true)
@NoArgsConstructor
@AllArgsConstructor
public class RecommendationIntent {

    private BigDecimal minPrice;
    private BigDecimal maxPrice;

    @Builder.Default
    private Set<String> dietaryExclusions = new LinkedHashSet<>();

    @Builder.Default
    private Set<String> tasteHints = new LinkedHashSet<>();

    @Builder.Default
    private Set<String> foodTerms = new LinkedHashSet<>();

    private SpiceConstraint spiceConstraint;
    private String semanticQueryText;

    public enum SpiceConstraint {
        NO_SPICY,
        NOT_TOO_SPICY
    }
}

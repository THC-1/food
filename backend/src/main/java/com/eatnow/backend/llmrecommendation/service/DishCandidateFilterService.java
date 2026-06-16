package com.eatnow.backend.llmrecommendation.service;

import com.eatnow.backend.llmrecommendation.dto.LlmRecommendationConstraints;
import com.eatnow.backend.llmrecommendation.intent.RecommendationIntent;
import com.eatnow.backend.llmrecommendation.mapper.LlmRecommendationMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

@Service
@RequiredArgsConstructor
public class DishCandidateFilterService {

    private final LlmRecommendationMapper recommendationMapper;

    public List<Long> selectAllowedDishIds(
            LlmRecommendationConstraints constraints,
            RecommendationIntent intent,
            int limit
    ) {
        DishCandidateFilter filter = toFilter(constraints, intent);
        return recommendationMapper.selectCandidateDishIds(filter, Math.max(1, limit));
    }

    public List<Long> selectProtectedDishIds(
            LlmRecommendationConstraints constraints,
            RecommendationIntent intent,
            List<String> explicitFoodTerms,
            int limit
    ) {
        if (explicitFoodTerms == null || explicitFoodTerms.isEmpty()) {
            return List.of();
        }
        List<String> terms = explicitFoodTerms.stream()
                .filter(StringUtils::hasText)
                .distinct()
                .toList();
        if (terms.isEmpty()) {
            return List.of();
        }
        return recommendationMapper.selectProtectedCandidateDishIds(toFilter(constraints, intent), terms, Math.max(1, limit));
    }

    private DishCandidateFilter toFilter(LlmRecommendationConstraints constraints, RecommendationIntent intent) {
        List<String> dietaryExclusions = intent == null || intent.getDietaryExclusions() == null
                ? new ArrayList<>()
                : new ArrayList<>(intent.getDietaryExclusions().stream()
                .filter(StringUtils::hasText)
                .distinct()
                .toList());
        if (intent != null && intent.getSpiceConstraint() == RecommendationIntent.SpiceConstraint.NO_SPICY
                && !dietaryExclusions.contains("辣")) {
            dietaryExclusions.add("辣");
        }
        return DishCandidateFilter.builder()
                .canteenId(constraints == null ? null : constraints.getCanteenId())
                .categoryId(constraints == null ? null : constraints.getCategoryId())
                .tagIds(constraints == null || constraints.getTagIds() == null
                        ? Collections.emptyList()
                        : new ArrayList<>(constraints.getTagIds()))
                .minPrice(firstNonNull(intent == null ? null : intent.getMinPrice(),
                        constraints == null ? null : constraints.getMinPrice()))
                .maxPrice(firstNonNull(intent == null ? null : intent.getMaxPrice(),
                        constraints == null ? null : constraints.getMaxPrice()))
                .dietaryExclusions(dietaryExclusions)
                .build();
    }

    private BigDecimal firstNonNull(BigDecimal first, BigDecimal fallback) {
        return first == null ? fallback : first;
    }
}

package com.eatnow.backend.llmrecommendation.service;

import com.eatnow.backend.llmrecommendation.dto.LlmRecommendationConstraints;
import com.eatnow.backend.llmrecommendation.intent.RecommendationIntent;
import com.eatnow.backend.llmrecommendation.mapper.LlmRecommendationMapper;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.math.BigDecimal;
import java.util.LinkedHashSet;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class DishCandidateFilterServiceTest {

    private final LlmRecommendationMapper mapper = mock(LlmRecommendationMapper.class);
    private final DishCandidateFilterService service = new DishCandidateFilterService(mapper);

    @Test
    void selectsAllowedDishIdsUsingTypedHardFilter() {
        LlmRecommendationConstraints constraints = new LlmRecommendationConstraints();
        constraints.setCanteenId(8L);
        constraints.setCategoryId(3L);
        constraints.setTagIds(List.of(11L, 12L));
        RecommendationIntent intent = RecommendationIntent.builder()
                .minPrice(BigDecimal.valueOf(10))
                .maxPrice(BigDecimal.valueOf(20))
                .dietaryExclusions(new LinkedHashSet<>(List.of("牛肉", "香菜")))
                .build();
        when(mapper.selectCandidateDishIds(org.mockito.ArgumentMatchers.any(), eq(50)))
                .thenReturn(List.of(5L, 2L));

        List<Long> dishIds = service.selectAllowedDishIds(constraints, intent, 50);

        assertThat(dishIds).containsExactly(5L, 2L);
        ArgumentCaptor<DishCandidateFilter> captor = ArgumentCaptor.forClass(DishCandidateFilter.class);
        verify(mapper).selectCandidateDishIds(captor.capture(), eq(50));
        DishCandidateFilter filter = captor.getValue();
        assertThat(filter.getCanteenId()).isEqualTo(8L);
        assertThat(filter.getCategoryId()).isEqualTo(3L);
        assertThat(filter.getTagIds()).containsExactly(11L, 12L);
        assertThat(filter.getMinPrice()).isEqualByComparingTo(BigDecimal.valueOf(10));
        assertThat(filter.getMaxPrice()).isEqualByComparingTo(BigDecimal.valueOf(20));
        assertThat(filter.getDietaryExclusions()).containsExactly("牛肉", "香菜");
    }

    @Test
    void explicitIntentBudgetOverridesRequestConstraintBudget() {
        LlmRecommendationConstraints constraints = new LlmRecommendationConstraints();
        constraints.setMinPrice(BigDecimal.valueOf(8));
        constraints.setMaxPrice(BigDecimal.valueOf(35));
        RecommendationIntent intent = RecommendationIntent.builder()
                .maxPrice(BigDecimal.valueOf(18))
                .build();
        when(mapper.selectCandidateDishIds(org.mockito.ArgumentMatchers.any(), eq(30)))
                .thenReturn(List.of(9L));

        service.selectAllowedDishIds(constraints, intent, 30);

        ArgumentCaptor<DishCandidateFilter> captor = ArgumentCaptor.forClass(DishCandidateFilter.class);
        verify(mapper).selectCandidateDishIds(captor.capture(), eq(30));
        assertThat(captor.getValue().getMinPrice()).isEqualByComparingTo(BigDecimal.valueOf(8));
        assertThat(captor.getValue().getMaxPrice()).isEqualByComparingTo(BigDecimal.valueOf(18));
    }

    @Test
    void selectsProtectedDishIdsUsingSameHardFilterAndExplicitTerms() {
        LlmRecommendationConstraints constraints = new LlmRecommendationConstraints();
        constraints.setCanteenId(8L);
        RecommendationIntent intent = RecommendationIntent.builder()
                .maxPrice(BigDecimal.valueOf(25))
                .dietaryExclusions(new LinkedHashSet<>(List.of("\u725b\u8089")))
                .build();
        when(mapper.selectProtectedCandidateDishIds(org.mockito.ArgumentMatchers.any(), eq(List.of("\u9e21\u6392")), eq(10)))
                .thenReturn(List.of(101L));

        List<Long> dishIds = service.selectProtectedDishIds(constraints, intent, List.of("\u9e21\u6392"), 10);

        assertThat(dishIds).containsExactly(101L);
        ArgumentCaptor<DishCandidateFilter> captor = ArgumentCaptor.forClass(DishCandidateFilter.class);
        verify(mapper).selectProtectedCandidateDishIds(captor.capture(), eq(List.of("\u9e21\u6392")), eq(10));
        assertThat(captor.getValue().getCanteenId()).isEqualTo(8L);
        assertThat(captor.getValue().getMaxPrice()).isEqualByComparingTo(BigDecimal.valueOf(25));
        assertThat(captor.getValue().getDietaryExclusions()).containsExactly("\u725b\u8089");
    }

    @Test
    void noSpicyConstraintAddsSpicyHardExclusion() {
        RecommendationIntent intent = RecommendationIntent.builder()
                .spiceConstraint(RecommendationIntent.SpiceConstraint.NO_SPICY)
                .build();
        when(mapper.selectCandidateDishIds(org.mockito.ArgumentMatchers.any(), eq(20)))
                .thenReturn(List.of(7L));

        service.selectAllowedDishIds(null, intent, 20);

        ArgumentCaptor<DishCandidateFilter> captor = ArgumentCaptor.forClass(DishCandidateFilter.class);
        verify(mapper).selectCandidateDishIds(captor.capture(), eq(20));
        assertThat(captor.getValue().getDietaryExclusions()).containsExactly("辣");
    }
}

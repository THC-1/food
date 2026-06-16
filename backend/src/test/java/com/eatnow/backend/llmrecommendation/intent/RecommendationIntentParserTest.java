package com.eatnow.backend.llmrecommendation.intent;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;

class RecommendationIntentParserTest {

    private final RecommendationIntentParser parser = new RecommendationIntentParser();

    @Test
    void parsesBudgetSpiceAndSemanticNeedWithoutInventingDietaryBan() {
        RecommendationIntent intent = parser.parse("最近胃不舒服，20元以内，别太辣，想吃热乎的");

        assertThat(intent.getMaxPrice()).isEqualByComparingTo(BigDecimal.valueOf(20));
        assertThat(intent.getSpiceConstraint()).isEqualTo(RecommendationIntent.SpiceConstraint.NOT_TOO_SPICY);
        assertThat(intent.getDietaryExclusions()).isEmpty();
        assertThat(intent.getSemanticQueryText()).contains("胃不舒服", "热乎");
    }

    @Test
    void parsesChineseBudgetAndExplicitDietaryExclusions() {
        RecommendationIntent intent = parser.parse("不要超过十五，不吃牛肉，不要香菜");

        assertThat(intent.getMaxPrice()).isEqualByComparingTo(BigDecimal.valueOf(15));
        assertThat(intent.getDietaryExclusions()).containsExactlyInAnyOrder("牛肉", "香菜");
    }

    @Test
    void treatsTeenBudgetAsFuzzyBudgetAndVagueAppetiteAsSemanticOnly() {
        RecommendationIntent intent = parser.parse("没胃口，十几块就行，想吃酸甜开胃的");

        assertThat(intent.getMaxPrice()).isEqualByComparingTo(BigDecimal.valueOf(19));
        assertThat(intent.getDietaryExclusions()).isEmpty();
        assertThat(intent.getTasteHints()).contains("酸甜", "开胃");
        assertThat(intent.getSemanticQueryText()).contains("没胃口", "酸甜", "开胃");
    }

    @Test
    void parsesBuLaAsNoSpicyInsteadOfPositiveSpicyTaste() {
        RecommendationIntent intent = parser.parse("只要不辣一种口味");

        assertThat(intent.getSpiceConstraint()).isEqualTo(RecommendationIntent.SpiceConstraint.NO_SPICY);
        assertThat(intent.getTasteHints()).doesNotContain("辣");
    }
}

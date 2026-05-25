package com.eatnow.backend.llmrecommendation.intent;

import org.junit.jupiter.api.Test;

import java.util.LinkedHashSet;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class ConversationIntentMergerTest {

    private final ConversationIntentMerger merger = new ConversationIntentMerger();

    @Test
    void confirmationUsesPendingDishAndRequestsRecommendation() {
        ConversationIntentState state = new ConversationIntentState();
        state.setSemanticQueryText("\u9e21\u6392");
        state.setExplicitFoodTerms(new LinkedHashSet<>(List.of("\u9e21\u6392")));
        state.setPendingConfirmation(new ConversationIntentState.PendingConfirmation(
                "DISH_OR_QUERY",
                "\u8c6a\u5927\u5927\u9e21\u6392",
                "\u9e21\u6392"
        ));

        EffectiveRecommendationIntent result = merger.merge(
                "\u5bf9",
                RecommendationIntent.builder().semanticQueryText("\u5bf9").build(),
                state,
                false
        );

        assertThat(result.recommendationRequested()).isTrue();
        assertThat(result.intent().getSemanticQueryText()).contains("\u8c6a\u5927\u5927\u9e21\u6392", "\u9e21\u6392");
        assertThat(result.explicitFoodTerms()).containsExactly("\u9e21\u6392", "\u8c6a\u5927\u5927\u9e21\u6392");
        assertThat(result.updatedState().getPendingConfirmation()).isNull();
    }

    @Test
    void genericRecommendInheritsPreviousFoodTermWhenStateExists() {
        ConversationIntentState state = new ConversationIntentState();
        state.setSemanticQueryText("\u8fa3\u7684 \u9e21\u8089 \u9e21\u6392");
        state.setExplicitFoodTerms(new LinkedHashSet<>(List.of("\u9e21\u8089", "\u9e21\u6392")));

        EffectiveRecommendationIntent result = merger.merge(
                "\u63a8\u8350\u4e00\u4e0b\u5427",
                RecommendationIntent.builder().semanticQueryText("\u63a8\u8350\u4e00\u4e0b\u5427").build(),
                state,
                true
        );

        assertThat(result.recommendationRequested()).isTrue();
        assertThat(result.intent().getSemanticQueryText()).isEqualTo("\u8fa3\u7684 \u9e21\u8089 \u9e21\u6392");
        assertThat(result.explicitFoodTerms()).containsExactly("\u9e21\u8089", "\u9e21\u6392");
    }

    @Test
    void genericRecommendWithoutStateStaysGeneric() {
        EffectiveRecommendationIntent result = merger.merge(
                "\u63a8\u8350\u4e00\u4e0b\u5427",
                RecommendationIntent.builder().semanticQueryText("\u63a8\u8350\u4e00\u4e0b\u5427").build(),
                null,
                true
        );

        assertThat(result.recommendationRequested()).isTrue();
        assertThat(result.intent().getSemanticQueryText()).isEqualTo("\u63a8\u8350\u4e00\u4e0b\u5427");
        assertThat(result.explicitFoodTerms()).isEmpty();
    }

    @Test
    void questionExtractsChickenCutletFoodTerm() {
        EffectiveRecommendationIntent result = merger.merge(
                "\u6709\u9e21\u6392\u5417\uff1f",
                RecommendationIntent.builder().semanticQueryText("\u6709\u9e21\u6392\u5417\uff1f").build(),
                null,
                false
        );

        assertThat(result.recommendationRequested()).isFalse();
        assertThat(result.explicitFoodTerms()).containsExactly("\u9e21\u6392");
        assertThat(result.updatedState().getSemanticQueryText()).contains("\u9e21\u6392");
    }

    @Test
    void clearingOldFoodTermRemovesItFromState() {
        ConversationIntentState state = new ConversationIntentState();
        state.setSemanticQueryText("\u8fa3\u7684 \u9e21\u8089 \u9e21\u6392");
        state.setExplicitFoodTerms(new LinkedHashSet<>(List.of("\u9e21\u8089", "\u9e21\u6392")));

        EffectiveRecommendationIntent result = merger.merge(
                "\u4e0d\u8981\u9e21\u6392\u4e86\uff0c\u6362\u6e05\u6de1\u70b9",
                RecommendationIntent.builder()
                        .semanticQueryText("\u4e0d\u8981\u9e21\u6392\u4e86\uff0c\u6362\u6e05\u6de1\u70b9")
                        .tasteHints(new LinkedHashSet<>(List.of("\u6e05\u6de1")))
                        .build(),
                state,
                false
        );

        assertThat(result.explicitFoodTerms()).containsExactly("\u9e21\u8089");
        assertThat(result.intent().getSemanticQueryText()).doesNotContain("\u9e21\u6392");
        assertThat(result.intent().getTasteHints()).contains("\u6e05\u6de1");
    }
}

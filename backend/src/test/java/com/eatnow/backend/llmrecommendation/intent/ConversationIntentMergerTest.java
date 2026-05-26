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
    void detailedCurrentRequestOverridesOldSemanticStateEvenWhenItAsksForRecommendation() {
        ConversationIntentState state = new ConversationIntentState();
        state.setSemanticQueryText("辣 重口味");
        state.setTasteHints(new LinkedHashSet<>(List.of("辣", "重口味")));

        EffectiveRecommendationIntent result = merger.merge(
                "清淡且便宜的你推荐一下",
                RecommendationIntent.builder()
                        .semanticQueryText("清淡 便宜 实惠")
                        .tasteHints(new LinkedHashSet<>(List.of("清淡")))
                        .build(),
                state,
                true
        );

        assertThat(result.recommendationRequested()).isTrue();
        assertThat(result.intent().getSemanticQueryText()).isEqualTo("清淡 便宜 实惠");
        assertThat(result.intent().getTasteHints()).containsExactly("清淡");
        assertThat(result.updatedState().getSemanticQueryText()).isEqualTo("清淡 便宜 实惠");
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

    @Test
    void tasteChangeClearsOldTasteHintsAndUsesNewOnes() {
        ConversationIntentState state = new ConversationIntentState();
        state.setSemanticQueryText("重口味 鸡肉");
        state.setExplicitFoodTerms(new LinkedHashSet<>(List.of("鸡肉")));
        state.setTasteHints(new LinkedHashSet<>(List.of("重口味")));

        EffectiveRecommendationIntent result = merger.merge(
                "换清淡点",
                RecommendationIntent.builder()
                        .semanticQueryText("换清淡点")
                        .tasteHints(new LinkedHashSet<>(List.of("清淡")))
                        .build(),
                state,
                false
        );

        assertThat(result.intent().getTasteHints()).containsExactly("清淡");
        assertThat(result.explicitFoodTerms()).containsExactly("鸡肉");
    }

    @Test
    void fullResetClearsEverything() {
        ConversationIntentState state = new ConversationIntentState();
        state.setSemanticQueryText("辣的 鸡肉 鸡排");
        state.setExplicitFoodTerms(new LinkedHashSet<>(List.of("鸡肉", "鸡排")));
        state.setTasteHints(new LinkedHashSet<>(List.of("辣")));

        EffectiveRecommendationIntent result = merger.merge(
                "算了随便推荐",
                RecommendationIntent.builder().semanticQueryText("算了随便推荐").build(),
                state,
                true
        );

        assertThat(result.intent().getTasteHints()).isEmpty();
        assertThat(result.explicitFoodTerms()).isEmpty();
    }

    @Test
    void changingTasteWithoutSpecifyingNewOneGoesNeutral() {
        ConversationIntentState state = new ConversationIntentState();
        state.setSemanticQueryText("重口味");
        state.setTasteHints(new LinkedHashSet<>(List.of("重口味")));

        EffectiveRecommendationIntent result = merger.merge(
                "换口味",
                RecommendationIntent.builder().semanticQueryText("换口味").build(),
                state,
                false
        );

        assertThat(result.intent().getTasteHints()).isEmpty();
    }


    @Test
    void wantTermExtractsFoodFromYaoYiGePattern() {
        EffectiveRecommendationIntent result = merger.merge(
                "我要一个炒饭",
                RecommendationIntent.builder().semanticQueryText("我要一个炒饭").build(),
                null,
                false
        );

        assertThat(result.explicitFoodTerms()).contains("炒饭");
        assertThat(result.updatedState().getSemanticQueryText()).contains("炒饭");
    }

    @Test
    void wantTermExtractsFoodFromLaiYiGePattern() {
        EffectiveRecommendationIntent result = merger.merge(
                "来一个鸡排",
                RecommendationIntent.builder().semanticQueryText("来一个鸡排").build(),
                null,
                false
        );

        assertThat(result.explicitFoodTerms()).contains("鸡排");
    }

    @Test
    void wantTermExtractsFoodFromYaoGePattern() {
        EffectiveRecommendationIntent result = merger.merge(
                "要个炒饭",
                RecommendationIntent.builder().semanticQueryText("要个炒饭").build(),
                null,
                false
        );

        assertThat(result.explicitFoodTerms()).contains("炒饭");
    }

    @Test
    void wantTermExtractsFoodFromLaiGePattern() {
        EffectiveRecommendationIntent result = merger.merge(
                "来个鸡腿",
                RecommendationIntent.builder().semanticQueryText("来个鸡腿").build(),
                null,
                false
        );

        assertThat(result.explicitFoodTerms()).contains("鸡腿");
    }

    @Test
    void newFoodTermAccumulatesWithExistingStateTerms() {
        ConversationIntentState state = new ConversationIntentState();
        state.setSemanticQueryText("鸡肉 鸡排");
        state.setExplicitFoodTerms(new LinkedHashSet<>(List.of("鸡肉", "鸡排")));

        EffectiveRecommendationIntent result = merger.merge(
                "要一个炒饭",
                RecommendationIntent.builder().semanticQueryText("要一个炒饭").build(),
                state,
                false
        );

        assertThat(result.explicitFoodTerms()).contains("鸡肉", "鸡排", "炒饭");
    }

    @Test
    void yaoLaDiBuExtractsFoodTerm() {
        ConversationIntentState state = new ConversationIntentState();
        state.setSemanticQueryText("我要一个炒饭");
        state.setExplicitFoodTerms(new LinkedHashSet<>(List.of("炒饭")));

        EffectiveRecommendationIntent result = merger.merge(
                "要辣的",
                RecommendationIntent.builder()
                        .semanticQueryText("要辣的")
                        .tasteHints(new LinkedHashSet<>(List.of("辣")))
                        .build(),
                state,
                false
        );

        // Food term 炒饭 should persist from state even though new message is about taste
        assertThat(result.explicitFoodTerms()).contains("炒饭");
        assertThat(result.intent().getTasteHints()).contains("辣");
    }

}

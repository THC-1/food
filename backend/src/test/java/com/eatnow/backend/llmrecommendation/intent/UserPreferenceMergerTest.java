package com.eatnow.backend.llmrecommendation.intent;

import com.eatnow.backend.llmrecommendation.service.LlmUserProfile;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.LinkedHashSet;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

class UserPreferenceMergerTest {

    private final RecommendationIntentParser parser = new RecommendationIntentParser();
    private final UserPreferenceMerger merger = new UserPreferenceMerger();

    @Test
    void conversationBudgetOverridesProfileBudget() {
        RecommendationIntent currentIntent = parser.parse("今天想吃20元以内的热汤");
        LlmUserProfile profile = LlmUserProfile.builder()
                .minPrice(BigDecimal.valueOf(10))
                .maxPrice(BigDecimal.valueOf(35))
                .avoidTags(new LinkedHashSet<>(Set.of("香菜")))
                .build();

        RecommendationIntent merged = merger.merge(currentIntent, profile);

        assertThat(merged.getMinPrice()).isEqualByComparingTo(BigDecimal.valueOf(10));
        assertThat(merged.getMaxPrice()).isEqualByComparingTo(BigDecimal.valueOf(20));
        assertThat(merged.getDietaryExclusions()).containsExactly("香菜");
        assertThat(merged.getSemanticQueryText()).contains("热汤");
    }

    @Test
    void explicitTasteHintCanOverrideProfileAvoidTag() {
        RecommendationIntent currentIntent = parser.parse("今天想吃辣一点的");
        LlmUserProfile profile = LlmUserProfile.builder()
                .avoidTags(new LinkedHashSet<>(Set.of("辣", "牛肉")))
                .build();

        RecommendationIntent merged = merger.merge(currentIntent, profile);

        assertThat(merged.getDietaryExclusions()).containsExactly("牛肉");
        assertThat(merged.getTasteHints()).contains("辣");
    }

    @Test
    void conversationTasteHintsReplaceProfileTasteHints() {
        RecommendationIntent currentIntent = parser.parse("今天想吃清淡一点");
        LlmUserProfile profile = LlmUserProfile.builder()
                .explicitTasteTags(new LinkedHashSet<>(Set.of("辣", "重口")))
                .build();

        RecommendationIntent merged = merger.merge(currentIntent, profile);

        assertThat(merged.getTasteHints()).containsExactly("清淡");
    }

    @Test
    void profileTasteHintsApplyWhenConversationHasNoTasteHints() {
        RecommendationIntent currentIntent = parser.parse("帮我推荐一下");
        LlmUserProfile profile = LlmUserProfile.builder()
                .explicitTasteTags(new LinkedHashSet<>(Set.of("清淡", "热汤")))
                .build();

        RecommendationIntent merged = merger.merge(currentIntent, profile);

        assertThat(merged.getTasteHints()).containsExactlyInAnyOrder("清淡", "热汤");
    }

    @Test
    void explicitDietaryExclusionCombinesWithNonConflictingProfileAvoidTags() {
        RecommendationIntent currentIntent = parser.parse("不吃牛肉，想吃清淡一点");
        LlmUserProfile profile = LlmUserProfile.builder()
                .avoidTags(new LinkedHashSet<>(Set.of("香菜")))
                .build();

        RecommendationIntent merged = merger.merge(currentIntent, profile);

        assertThat(merged.getDietaryExclusions()).containsExactly("牛肉", "香菜");
        assertThat(merged.getTasteHints()).contains("清淡");
    }

    @Test
    void currentNoSpicyConstraintBlocksProfileSpicyTasteHint() {
        RecommendationIntent currentIntent = parser.parse("不要辣");
        LlmUserProfile profile = LlmUserProfile.builder()
                .explicitTasteTags(new LinkedHashSet<>(Set.of("辣", "重口")))
                .build();

        RecommendationIntent merged = merger.merge(currentIntent, profile);

        assertThat(merged.getSpiceConstraint()).isEqualTo(RecommendationIntent.SpiceConstraint.NO_SPICY);
        assertThat(merged.getTasteHints()).isEmpty();
    }
}

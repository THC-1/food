package com.eatnow.backend.llmrecommendation.intent;

import java.util.LinkedHashSet;
import java.util.Set;

public record EffectiveRecommendationIntent(
        RecommendationIntent intent,
        ConversationIntentState updatedState,
        boolean recommendationRequested,
        Set<String> explicitFoodTerms,
        boolean confirmedPending
) {
    public EffectiveRecommendationIntent {
        explicitFoodTerms = explicitFoodTerms == null ? new LinkedHashSet<>() : new LinkedHashSet<>(explicitFoodTerms);
    }
}

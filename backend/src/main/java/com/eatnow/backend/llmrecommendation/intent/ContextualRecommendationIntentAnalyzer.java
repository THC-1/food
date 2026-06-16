package com.eatnow.backend.llmrecommendation.intent;

import com.eatnow.backend.llmrecommendation.service.LlmUserProfile;

import java.util.List;

public interface ContextualRecommendationIntentAnalyzer extends RecommendationIntentAnalyzer {

    RecommendationIntent parse(String message, Context context);

    record Context(
            ConversationIntentState conversationIntentState,
            LlmUserProfile profile,
            List<String> conversationHistory,
            boolean recommendationRequested
    ) {
        public Context {
            conversationHistory = conversationHistory == null ? List.of() : List.copyOf(conversationHistory);
        }
    }
}

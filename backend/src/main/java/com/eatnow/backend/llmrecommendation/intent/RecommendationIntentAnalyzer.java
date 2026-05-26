package com.eatnow.backend.llmrecommendation.intent;

public interface RecommendationIntentAnalyzer {

    RecommendationIntent parse(String message);
}

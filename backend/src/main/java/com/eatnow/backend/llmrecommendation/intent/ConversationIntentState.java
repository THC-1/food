package com.eatnow.backend.llmrecommendation.intent;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.LinkedHashSet;
import java.util.Set;

@Data
@NoArgsConstructor
public class ConversationIntentState {

    private String semanticQueryText;
    private Set<String> explicitFoodTerms = new LinkedHashSet<>();
    private Set<String> tasteHints = new LinkedHashSet<>();
    private PendingConfirmation pendingConfirmation;
    private LocalDateTime updatedAt;

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class PendingConfirmation {
        private String type;
        private String text;
        private String sourceQuery;
    }
}

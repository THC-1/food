package com.eatnow.backend.llmrecommendation.intent;

import com.eatnow.backend.llmrecommendation.service.LlmUserProfile;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import java.util.LinkedHashSet;
import java.util.Set;

@Component
public class UserPreferenceMerger {

    public RecommendationIntent merge(RecommendationIntent currentIntent, LlmUserProfile profile) {
        RecommendationIntent safeIntent = currentIntent == null ? new RecommendationIntent() : currentIntent;
        RecommendationIntent merged = safeIntent.toBuilder()
                .dietaryExclusions(new LinkedHashSet<>(safeIntent.getDietaryExclusions()))
                .tasteHints(new LinkedHashSet<>(safeIntent.getTasteHints()))
                .build();

        if (profile == null) {
            return merged;
        }
        if (merged.getMinPrice() == null) {
            merged.setMinPrice(profile.getMinPrice());
        }
        if (merged.getMaxPrice() == null) {
            merged.setMaxPrice(profile.getMaxPrice());
        }
        if (merged.getTasteHints().isEmpty() && merged.getSpiceConstraint() == null) {
            mergeProfileTasteHints(merged, profile.getExplicitTasteTags());
        }
        mergeProfileAvoidTags(merged, profile.getAvoidTags());
        return merged;
    }

    private void mergeProfileTasteHints(RecommendationIntent merged, Set<String> profileTasteTags) {
        if (profileTasteTags == null) {
            return;
        }
        for (String tag : profileTasteTags) {
            if (StringUtils.hasText(tag)) {
                merged.getTasteHints().add(tag);
            }
        }
    }

    private void mergeProfileAvoidTags(RecommendationIntent merged, Set<String> profileAvoidTags) {
        if (profileAvoidTags == null) {
            return;
        }
        for (String tag : profileAvoidTags) {
            if (!StringUtils.hasText(tag) || isOverriddenByCurrentTaste(tag, merged.getTasteHints())) {
                continue;
            }
            merged.getDietaryExclusions().add(tag);
        }
    }

    private boolean isOverriddenByCurrentTaste(String avoidTag, Set<String> tasteHints) {
        for (String tasteHint : tasteHints) {
            if (avoidTag.equals(tasteHint) || tasteHint.contains(avoidTag) || avoidTag.contains(tasteHint)) {
                return true;
            }
        }
        return false;
    }
}

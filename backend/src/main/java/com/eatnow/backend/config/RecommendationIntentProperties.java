package com.eatnow.backend.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;

@Data
@ConfigurationProperties(prefix = "eatnow.recommendation-intent")
public class RecommendationIntentProperties {

    private boolean useUserPreferences = true;
    private boolean conversationOverridesProfile = true;
    private boolean semanticQueryRewriteEnabled = true;
}

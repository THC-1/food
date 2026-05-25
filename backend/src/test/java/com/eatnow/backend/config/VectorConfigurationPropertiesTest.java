package com.eatnow.backend.config;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class VectorConfigurationPropertiesTest {

    @Test
    void vectorPropertiesDefaultToSafeLocalQdrantDishCollectionSettings() {
        VectorProperties properties = new VectorProperties();

        assertThat(properties.isEnabled()).isFalse();
        assertThat(properties.isDevEndpointsEnabled()).isFalse();
        assertThat(properties.getSearchTopK()).isEqualTo(50);
        assertThat(properties.getMinScore()).isEqualByComparingTo("0.35");
        assertThat(properties.getFilteredCandidateLimit()).isEqualTo(500);
        assertThat(properties.getQdrant().getUrl()).isEqualTo("http://localhost:6333");
        assertThat(properties.getQdrant().getCollectionName()).isEqualTo("eatnow_dishes");
        assertThat(properties.getQdrant().getVectorSize()).isEqualTo(1024);
        assertThat(properties.getQdrant().getDistance()).isEqualTo("Cosine");
        assertThat(properties.getQdrant().isAutoCreateCollection()).isTrue();
    }

    @Test
    void embeddingPropertiesDefaultToAliyunTextEmbeddingV4() {
        EmbeddingProperties properties = new EmbeddingProperties();

        assertThat(properties.getProvider()).isEqualTo("aliyun");
        assertThat(properties.getBaseUrl()).isEqualTo("https://dashscope.aliyuncs.com/compatible-mode/v1");
        assertThat(properties.getModel()).isEqualTo("text-embedding-v4");
        assertThat(properties.getVectorSize()).isEqualTo(1024);
        assertThat(properties.getTimeoutSeconds()).isEqualTo(20);
    }

    @Test
    void recommendationIntentDefaultsPreferConversationOverrides() {
        RecommendationIntentProperties properties = new RecommendationIntentProperties();

        assertThat(properties.isUseUserPreferences()).isTrue();
        assertThat(properties.isConversationOverridesProfile()).isTrue();
        assertThat(properties.isSemanticQueryRewriteEnabled()).isTrue();
    }
}

package com.eatnow.backend.vector;

import com.eatnow.backend.config.EmbeddingProperties;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class AliyunEmbeddingClientTest {

    @Test
    void parsesOpenAiCompatibleEmbeddingResponse() {
        EmbeddingProperties properties = new EmbeddingProperties();
        properties.setVectorSize(3);
        AliyunEmbeddingClient client = new AliyunEmbeddingClient(null, properties);

        double[] vector = client.parseEmbeddingResponse("""
                {
                  "data": [
                    {"embedding": [0.1, 0.2, 0.3]}
                  ]
                }
                """);

        assertThat(vector).containsExactly(0.1, 0.2, 0.3);
    }

    @Test
    void parsesOpenAiCompatibleBatchEmbeddingResponse() {
        EmbeddingProperties properties = new EmbeddingProperties();
        properties.setVectorSize(2);
        AliyunEmbeddingClient client = new AliyunEmbeddingClient(null, properties);

        var vectors = client.parseEmbeddingBatchResponse("""
                {
                  "data": [
                    {"embedding": [0.1, 0.2]},
                    {"embedding": [0.3, 0.4]}
                  ]
                }
                """, 2);

        assertThat(vectors).hasSize(2);
        assertThat(vectors.get(0)).containsExactly(0.1, 0.2);
        assertThat(vectors.get(1)).containsExactly(0.3, 0.4);
    }

    @Test
    void rejectsUnexpectedBatchEmbeddingCount() {
        EmbeddingProperties properties = new EmbeddingProperties();
        properties.setVectorSize(2);
        AliyunEmbeddingClient client = new AliyunEmbeddingClient(null, properties);

        assertThatThrownBy(() -> client.parseEmbeddingBatchResponse("""
                {"data":[{"embedding":[0.1,0.2]}]}
                """, 2))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("vector count");
    }

    @Test
    void rejectsUnexpectedEmbeddingVectorSize() {
        EmbeddingProperties properties = new EmbeddingProperties();
        properties.setVectorSize(4);
        AliyunEmbeddingClient client = new AliyunEmbeddingClient(null, properties);

        assertThatThrownBy(() -> client.parseEmbeddingResponse("""
                {"data":[{"embedding":[0.1,0.2,0.3]}]}
                """))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Embedding vector size");
    }
}

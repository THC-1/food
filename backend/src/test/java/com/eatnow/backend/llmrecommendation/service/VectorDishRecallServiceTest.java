package com.eatnow.backend.llmrecommendation.service;

import com.eatnow.backend.config.VectorProperties;
import com.eatnow.backend.vector.DishVectorDocument;
import com.eatnow.backend.vector.DishVectorSearchResult;
import com.eatnow.backend.vector.DishVectorStore;
import com.eatnow.backend.vector.EmbeddingClient;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class VectorDishRecallServiceTest {

    @Test
    void embedsSemanticTextAndReturnsOrderedDishIdsWithScores() {
        VectorProperties properties = new VectorProperties();
        properties.setSearchTopK(3);
        properties.setMinScore(new BigDecimal("0.42"));
        RecordingEmbeddingClient embeddingClient = new RecordingEmbeddingClient(new double[]{0.1, 0.2});
        RecordingDishVectorStore vectorStore = new RecordingDishVectorStore(List.of(
                result(9L, 0.88),
                result(3L, 0.72)
        ));
        VectorDishRecallService service = new VectorDishRecallService(embeddingClient, vectorStore, properties);

        List<VectorDishRecallService.RecalledDish> recalled = service.recall("warm soup", null);

        assertThat(embeddingClient.lastInput).isEqualTo("warm soup");
        assertThat(vectorStore.lastVector).containsExactly(0.1, 0.2);
        assertThat(vectorStore.lastLimit).isEqualTo(3);
        assertThat(vectorStore.lastMinScore).isEqualTo(0.42);
        assertThat(vectorStore.lastAllowedDishIds).isNull();
        assertThat(recalled)
                .extracting(VectorDishRecallService.RecalledDish::dishId)
                .containsExactly(9L, 3L);
        assertThat(recalled)
                .extracting(VectorDishRecallService.RecalledDish::score)
                .containsExactly(0.88, 0.72);
    }

    @Test
    void passesSmallAllowedDishIdSetToVectorStoreFilter() {
        VectorProperties properties = new VectorProperties();
        properties.setSearchTopK(5);
        properties.setFilteredCandidateLimit(10);
        RecordingEmbeddingClient embeddingClient = new RecordingEmbeddingClient(new double[]{0.3, 0.4});
        RecordingDishVectorStore vectorStore = new RecordingDishVectorStore(List.of(result(6L, 0.91)));
        VectorDishRecallService service = new VectorDishRecallService(embeddingClient, vectorStore, properties);

        List<VectorDishRecallService.RecalledDish> recalled = service.recall("high protein", List.of(4L, 6L, 8L));

        assertThat(vectorStore.lastAllowedDishIds).containsExactly(4L, 6L, 8L);
        assertThat(vectorStore.lastLimit).isEqualTo(5);
        assertThat(recalled)
                .extracting(VectorDishRecallService.RecalledDish::dishId)
                .containsExactly(6L);
    }

    @Test
    void postFiltersLargeAllowedDishIdSetAfterExpandedRecall() {
        VectorProperties properties = new VectorProperties();
        properties.setSearchTopK(2);
        properties.setFilteredCandidateLimit(4);
        RecordingEmbeddingClient embeddingClient = new RecordingEmbeddingClient(new double[]{0.5, 0.6});
        RecordingDishVectorStore vectorStore = new RecordingDishVectorStore(List.of(
                result(11L, 0.95),
                result(99L, 0.90),
                result(13L, 0.83),
                result(15L, 0.74)
        ));
        VectorDishRecallService service = new VectorDishRecallService(embeddingClient, vectorStore, properties);

        List<VectorDishRecallService.RecalledDish> recalled = service.recall("light dinner", List.of(10L, 11L, 12L, 13L, 14L, 15L));

        assertThat(vectorStore.lastAllowedDishIds).isNull();
        assertThat(vectorStore.lastLimit).isEqualTo(4);
        assertThat(recalled)
                .extracting(VectorDishRecallService.RecalledDish::dishId)
                .containsExactly(11L, 13L);
    }

    @Test
    void returnsFallbackResultWhenEmbeddingFailsAndFallbackEnabled() {
        VectorProperties properties = new VectorProperties();
        properties.setFallbackToSqlOnFailure(true);
        VectorDishRecallService service = new VectorDishRecallService(
                input -> {
                    throw new IllegalStateException("embedding down");
                },
                new RecordingDishVectorStore(List.of()),
                properties
        );

        VectorDishRecallService.RecallResult result = service.recallWithDiagnostics("warm soup", List.of(1L));

        assertThat(result.dishes()).isEmpty();
        assertThat(result.fallbackUsed()).isTrue();
        assertThat(result.fallbackReason()).isEqualTo("embedding_failed");
    }

    @Test
    void rethrowsEmbeddingFailureWhenFallbackDisabled() {
        VectorProperties properties = new VectorProperties();
        properties.setFallbackToSqlOnFailure(false);
        VectorDishRecallService service = new VectorDishRecallService(
                input -> {
                    throw new IllegalStateException("embedding down");
                },
                new RecordingDishVectorStore(List.of()),
                properties
        );

        assertThatThrownBy(() -> service.recallWithDiagnostics("warm soup", List.of(1L)))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("embedding down");
    }

    @Test
    void returnsFallbackResultWhenQdrantSearchFailsAndFallbackEnabled() {
        VectorProperties properties = new VectorProperties();
        properties.setFallbackToSqlOnFailure(true);
        VectorDishRecallService service = new VectorDishRecallService(
                new RecordingEmbeddingClient(new double[]{0.1}),
                new FailingDishVectorStore(),
                properties
        );

        VectorDishRecallService.RecallResult result = service.recallWithDiagnostics("warm soup", List.of(1L));

        assertThat(result.dishes()).isEmpty();
        assertThat(result.fallbackUsed()).isTrue();
        assertThat(result.fallbackReason()).isEqualTo("qdrant_search_failed");
    }

    private static DishVectorSearchResult result(Long dishId, Double score) {
        return new DishVectorSearchResult(dishId, score, "dish-" + dishId, "category", List.of(), "text");
    }

    private static class RecordingEmbeddingClient implements EmbeddingClient {

        private final double[] vector;
        private String lastInput;

        private RecordingEmbeddingClient(double[] vector) {
            this.vector = vector;
        }

        @Override
        public double[] embed(String input) {
            lastInput = input;
            return vector;
        }
    }

    private static class RecordingDishVectorStore implements DishVectorStore {

        private final List<DishVectorSearchResult> results;
        private double[] lastVector;
        private int lastLimit;
        private Double lastMinScore;
        private List<Long> lastAllowedDishIds;

        private RecordingDishVectorStore(List<DishVectorSearchResult> results) {
            this.results = results;
        }

        @Override
        public void upsert(DishVectorDocument document, String vectorText, double[] vector) {
        }

        @Override
        public List<DishVectorSearchResult> search(double[] vector, int limit, Double minScore) {
            lastVector = vector;
            lastLimit = limit;
            lastMinScore = minScore;
            lastAllowedDishIds = null;
            return results;
        }

        @Override
        public List<DishVectorSearchResult> search(
                double[] vector,
                int limit,
                Double minScore,
                List<Long> allowedDishIds
        ) {
            lastVector = vector;
            lastLimit = limit;
            lastMinScore = minScore;
            lastAllowedDishIds = allowedDishIds;
            return results;
        }
    }

    private static class FailingDishVectorStore implements DishVectorStore {

        @Override
        public void upsert(DishVectorDocument document, String vectorText, double[] vector) {
        }

        @Override
        public List<DishVectorSearchResult> search(double[] vector, int limit, Double minScore) {
            throw new IllegalStateException("qdrant down");
        }
    }
}

package com.eatnow.backend.vector;

import com.eatnow.backend.config.VectorProperties;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class DishVectorSearchServiceTest {

    @Test
    void searchEmbedsQueryAndDelegatesToVectorStore() {
        VectorProperties properties = new VectorProperties();
        properties.setSearchTopK(5);
        properties.setMinScore(new java.math.BigDecimal("0.4"));
        RecordingEmbeddingClient embeddingClient = new RecordingEmbeddingClient(new double[]{0.1, 0.2});
        RecordingDishVectorStore vectorStore = new RecordingDishVectorStore();
        DishVectorSearchService searchService = new DishVectorSearchService(embeddingClient, vectorStore, properties);

        List<DishVectorSearchResult> results = searchService.search("想吃清淡有汤的", null);

        assertThat(embeddingClient.lastInput).isEqualTo("想吃清淡有汤的");
        assertThat(vectorStore.lastVector).containsExactly(0.1, 0.2);
        assertThat(vectorStore.lastLimit).isEqualTo(5);
        assertThat(vectorStore.lastMinScore).isEqualTo(0.4);
        assertThat(results).containsExactly(new DishVectorSearchResult(7L, 0.88, "鸡蛋羹", "小吃", List.of("清淡"), "菜品：鸡蛋羹"));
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

        private double[] lastVector;
        private int lastLimit;
        private Double lastMinScore;

        @Override
        public void upsert(DishVectorDocument document, String vectorText, double[] vector) {
        }

        @Override
        public List<DishVectorSearchResult> search(double[] vector, int limit, Double minScore) {
            lastVector = vector;
            lastLimit = limit;
            lastMinScore = minScore;
            return List.of(new DishVectorSearchResult(7L, 0.88, "鸡蛋羹", "小吃", List.of("清淡"), "菜品：鸡蛋羹"));
        }
    }
}

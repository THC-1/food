package com.eatnow.backend.vector;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class DishVectorIndexServiceTest {

    @Test
    void buildsEmbedsAndUpsertsDishVectorDocument() {
        RecordingEmbeddingClient embeddingClient = new RecordingEmbeddingClient(new double[]{0.1, 0.2, 0.3});
        RecordingDishVectorStore vectorStore = new RecordingDishVectorStore();
        DishVectorIndexService service = new DishVectorIndexService(
                new DishVectorTextBuilder(),
                embeddingClient,
                vectorStore
        );
        DishVectorDocument document = new DishVectorDocument(
                9L,
                4L,
                "菌菇鸡汤饭",
                "盖饭",
                "热汤，菌菇，鸡肉",
                List.of("清淡", "暖胃")
        );

        service.indexDish(document);

        assertThat(embeddingClient.lastInput).isEqualTo("""
                菜品：菌菇鸡汤饭
                分类：盖饭
                描述：热汤，菌菇，鸡肉
                标签：清淡、暖胃
                """.stripTrailing());
        assertThat(vectorStore.lastDocument).isEqualTo(document);
        assertThat(vectorStore.lastText).isEqualTo(embeddingClient.lastInput);
        assertThat(vectorStore.lastVector).containsExactly(0.1, 0.2, 0.3);
    }

    @Test
    void indexesDishVectorDocumentsInBatch() {
        RecordingEmbeddingClient embeddingClient = new RecordingEmbeddingClient(
                List.of(new double[]{0.1, 0.2}, new double[]{0.3, 0.4})
        );
        RecordingDishVectorStore vectorStore = new RecordingDishVectorStore();
        DishVectorIndexService service = new DishVectorIndexService(
                new DishVectorTextBuilder(),
                embeddingClient,
                vectorStore
        );
        List<DishVectorDocument> documents = List.of(
                new DishVectorDocument(1L, 1L, "dish-1", "category", "desc", List.of("tag")),
                new DishVectorDocument(2L, 1L, "dish-2", "category", "desc", List.of("tag"))
        );

        service.indexDishes(documents);

        assertThat(embeddingClient.lastInputs).hasSize(2);
        assertThat(vectorStore.lastBatch)
                .extracting(DishVectorIndexService.IndexedDishVector::document)
                .containsExactlyElementsOf(documents);
        assertThat(vectorStore.lastBatch)
                .extracting(indexed -> indexed.vector()[0])
                .containsExactly(0.1, 0.3);
    }

    private static class RecordingEmbeddingClient implements EmbeddingClient {

        private final List<double[]> vectors;
        private String lastInput;
        private List<String> lastInputs = List.of();

        private RecordingEmbeddingClient(double[] vector) {
            this.vectors = List.of(vector);
        }

        private RecordingEmbeddingClient(List<double[]> vectors) {
            this.vectors = vectors;
        }

        @Override
        public double[] embed(String input) {
            lastInput = input;
            return vectors.get(0);
        }

        @Override
        public List<double[]> embedBatch(List<String> inputs) {
            lastInputs = inputs;
            return vectors;
        }
    }

    private static class RecordingDishVectorStore implements DishVectorStore {

        private DishVectorDocument lastDocument;
        private String lastText;
        private double[] lastVector;
        private List<DishVectorIndexService.IndexedDishVector> lastBatch = List.of();

        @Override
        public void upsert(DishVectorDocument document, String vectorText, double[] vector) {
            lastDocument = document;
            lastText = vectorText;
            lastVector = vector;
        }

        @Override
        public void upsertBatch(List<DishVectorIndexService.IndexedDishVector> vectors) {
            lastBatch = vectors;
        }

        @Override
        public List<DishVectorSearchResult> search(double[] vector, int limit, Double minScore) {
            return List.of();
        }
    }
}

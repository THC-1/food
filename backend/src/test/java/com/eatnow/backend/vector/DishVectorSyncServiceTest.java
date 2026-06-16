package com.eatnow.backend.vector;

import com.eatnow.backend.config.VectorProperties;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class DishVectorSyncServiceTest {

    @Test
    void rebuildIndexesRepositoryDocumentsInBatchesAndDeletesNonIndexableVectors() {
        List<DishVectorDocument> documents = documents();
        RecordingIndexService indexService = new RecordingIndexService();
        RecordingDishVectorStore vectorStore = new RecordingDishVectorStore();
        DishVectorSyncService syncService = service(documents, List.of(99L, 100L), indexService, vectorStore, 2);

        DishVectorSyncService.RebuildResult result = syncService.rebuildDishVectors();

        assertThat(result.indexedCount()).isEqualTo(3);
        assertThat(result.failedCount()).isZero();
        assertThat(result.failedDishIds()).isEmpty();
        assertThat(result.deletedCount()).isEqualTo(2);
        assertThat(result.deleteFailedCount()).isZero();
        assertThat(indexService.indexedBatches)
                .extracting(batch -> batch.stream().map(DishVectorDocument::dishId).toList())
                .containsExactly(List.of(1L, 2L), List.of(3L));
        assertThat(vectorStore.deletedDishIds).containsExactly(99L, 100L);
    }

    @Test
    void rebuildFallsBackToPerDishIndexingAndReportsFailedDishIdsWhenBatchFails() {
        List<DishVectorDocument> documents = documents();
        RecordingIndexService indexService = new RecordingIndexService();
        indexService.failBatches = true;
        indexService.failedSingleDishIds.add(2L);
        RecordingDishVectorStore vectorStore = new RecordingDishVectorStore();
        DishVectorSyncService syncService = service(documents, List.of(), indexService, vectorStore, 3);

        DishVectorSyncService.RebuildResult result = syncService.rebuildDishVectors();

        assertThat(result.indexedCount()).isEqualTo(2);
        assertThat(result.failedCount()).isEqualTo(1);
        assertThat(result.failedDishIds()).containsExactly(2L);
        assertThat(indexService.indexedDocuments)
                .extracting(DishVectorDocument::dishId)
                .containsExactly(1L, 3L);
    }

    @Test
    void rebuildReportsDeleteFailures() {
        RecordingIndexService indexService = new RecordingIndexService();
        RecordingDishVectorStore vectorStore = new RecordingDishVectorStore();
        vectorStore.failDeletes = true;
        DishVectorSyncService syncService = service(List.of(), List.of(9L, 10L), indexService, vectorStore, 10);

        DishVectorSyncService.RebuildResult result = syncService.rebuildDishVectors();

        assertThat(result.deletedCount()).isZero();
        assertThat(result.deleteFailedCount()).isEqualTo(2);
        assertThat(result.deleteFailedDishIds()).containsExactly(9L, 10L);
    }

    @Test
    void previewReportsIndexableDishCountWithoutIndexing() {
        RecordingIndexService indexService = new RecordingIndexService();
        RecordingDishVectorStore vectorStore = new RecordingDishVectorStore();
        DishVectorSyncService syncService = service(documents(), List.of(), indexService, vectorStore, 2);

        DishVectorSyncService.RebuildPreview preview = syncService.previewRebuildDishVectors();

        assertThat(preview.indexableCount()).isEqualTo(3);
        assertThat(indexService.indexedDocuments).isEmpty();
        assertThat(indexService.indexedBatches).isEmpty();
        assertThat(vectorStore.deletedDishIds).isEmpty();
    }

    @Test
    void syncDishVectorIndexesSingleDishWhenItIsIndexable() {
        RecordingIndexService indexService = new RecordingIndexService();
        RecordingDishVectorStore vectorStore = new RecordingDishVectorStore();
        DishVectorSyncService syncService = service(documents(), List.of(), indexService, vectorStore, 2);

        DishVectorSyncService.SyncResult result = syncService.syncDishVector(2L);

        assertThat(result.dishId()).isEqualTo(2L);
        assertThat(result.indexed()).isTrue();
        assertThat(result.deleted()).isFalse();
        assertThat(indexService.indexedDocuments)
                .extracting(DishVectorDocument::dishId)
                .containsExactly(2L);
        assertThat(vectorStore.deletedDishIds).isEmpty();
    }

    @Test
    void syncDishVectorDeletesExistingVectorWhenDishIsNotIndexable() {
        RecordingIndexService indexService = new RecordingIndexService();
        RecordingDishVectorStore vectorStore = new RecordingDishVectorStore();
        DishVectorSyncService syncService = service(documents(), List.of(), indexService, vectorStore, 2);

        DishVectorSyncService.SyncResult result = syncService.syncDishVector(8L);

        assertThat(result.dishId()).isEqualTo(8L);
        assertThat(result.indexed()).isFalse();
        assertThat(result.deleted()).isTrue();
        assertThat(indexService.indexedDocuments).isEmpty();
        assertThat(vectorStore.deletedDishIds).containsExactly(8L);
    }

    @Test
    void statusReportsIndexableIndexedAndPendingCounts() {
        RecordingIndexService indexService = new RecordingIndexService();
        RecordingDishVectorStore vectorStore = new RecordingDishVectorStore();
        vectorStore.indexedCount = 2;
        DishVectorSyncService syncService = service(documents(), List.of(), indexService, vectorStore, 2);

        DishVectorSyncService.VectorStatus status = syncService.getDishVectorStatus();

        assertThat(status.indexableCount()).isEqualTo(3);
        assertThat(status.indexedCount()).isEqualTo(2);
        assertThat(status.pendingCount()).isEqualTo(1);
    }

    private DishVectorSyncService service(
            List<DishVectorDocument> indexableDocuments,
            List<Long> nonIndexableDishIds,
            RecordingIndexService indexService,
            RecordingDishVectorStore vectorStore,
            int batchSize
    ) {
        VectorProperties properties = new VectorProperties();
        properties.setIndexingBatchSize(batchSize);
        return new DishVectorSyncService(
                new RecordingRepository(indexableDocuments, nonIndexableDishIds),
                indexService,
                vectorStore,
                properties
        );
    }

    private List<DishVectorDocument> documents() {
        return List.of(
                new DishVectorDocument(1L, 10L, "dish-1", "category", "desc", List.of("tag")),
                new DishVectorDocument(2L, 10L, "dish-2", "category", "desc", List.of("tag")),
                new DishVectorDocument(3L, 10L, "dish-3", "category", "desc", List.of("tag"))
        );
    }

    private static class RecordingRepository implements DishVectorDocumentRepository {

        private final List<DishVectorDocument> indexableDocuments;
        private final List<Long> nonIndexableDishIds;

        private RecordingRepository(List<DishVectorDocument> indexableDocuments, List<Long> nonIndexableDishIds) {
            this.indexableDocuments = indexableDocuments;
            this.nonIndexableDishIds = nonIndexableDishIds;
        }

        @Override
        public List<DishVectorDocument> findIndexableDishes() {
            return indexableDocuments;
        }

        @Override
        public List<DishVectorDocument> findIndexableDishById(Long dishId) {
            return indexableDocuments.stream()
                    .filter(document -> document.dishId().equals(dishId))
                    .toList();
        }

        @Override
        public List<Long> findNonIndexableDishIds() {
            return nonIndexableDishIds;
        }
    }

    private static class RecordingIndexService extends DishVectorIndexService {

        private final List<DishVectorDocument> indexedDocuments = new ArrayList<>();
        private final List<List<DishVectorDocument>> indexedBatches = new ArrayList<>();
        private final List<Long> failedSingleDishIds = new ArrayList<>();
        private boolean failBatches;

        private RecordingIndexService() {
            super(new DishVectorTextBuilder(), input -> new double[]{0.1}, new RecordingDishVectorStore());
        }

        @Override
        public void indexDish(DishVectorDocument document) {
            if (failedSingleDishIds.contains(document.dishId())) {
                throw new IllegalStateException("failed dish " + document.dishId());
            }
            indexedDocuments.add(document);
        }

        @Override
        public void indexDishes(List<DishVectorDocument> documents) {
            if (failBatches) {
                throw new IllegalStateException("batch failed");
            }
            indexedBatches.add(List.copyOf(documents));
        }
    }

    private static class RecordingDishVectorStore implements DishVectorStore {

        private final List<Long> deletedDishIds = new ArrayList<>();
        private boolean failDeletes;
        private int indexedCount;

        @Override
        public void upsert(DishVectorDocument document, String vectorText, double[] vector) {
        }

        @Override
        public void deleteByDishIds(List<Long> dishIds) {
            if (failDeletes) {
                throw new IllegalStateException("delete failed");
            }
            deletedDishIds.addAll(dishIds);
        }

        @Override
        public List<DishVectorSearchResult> search(double[] vector, int limit, Double minScore) {
            return List.of();
        }

        @Override
        public int countIndexedDishVectors() {
            return indexedCount;
        }
    }
}

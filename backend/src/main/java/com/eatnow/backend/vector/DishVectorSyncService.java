package com.eatnow.backend.vector;

import com.eatnow.backend.config.VectorProperties;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

@Service
@RequiredArgsConstructor
@Slf4j
public class DishVectorSyncService {

    private final DishVectorDocumentRepository documentRepository;
    private final DishVectorIndexService indexService;
    private final DishVectorStore vectorStore;
    private final VectorProperties properties;

    public RebuildResult rebuildDishVectors() {
        List<DishVectorDocument> documents = documentRepository.findIndexableDishes();
        List<Long> failedDishIds = new ArrayList<>();
        int indexedCount = 0;

        int batchSize = Math.max(1, properties.getIndexingBatchSize());
        for (int offset = 0; offset < documents.size(); offset += batchSize) {
            List<DishVectorDocument> batch = documents.subList(offset, Math.min(offset + batchSize, documents.size()));
            try {
                indexService.indexDishes(batch);
                indexedCount += batch.size();
            } catch (RuntimeException exception) {
                log.warn("Dish vector batch indexing failed, falling back to per-dish indexing, batchDishIds={}",
                        batch.stream().map(DishVectorDocument::dishId).toList(),
                        exception);
                for (DishVectorDocument document : batch) {
                    try {
                        indexService.indexDish(document);
                        indexedCount++;
                    } catch (RuntimeException itemException) {
                        failedDishIds.add(document.dishId());
                        log.warn("Dish vector indexing failed, dishId={}", document.dishId(), itemException);
                    }
                }
            }
        }

        DeleteResult deleteResult = deleteNonIndexableDishVectors();
        log.info("Dish vector rebuild completed, indexedCount={}, failedCount={}, deletedCount={}, deleteFailedCount={}",
                indexedCount,
                failedDishIds.size(),
                deleteResult.deletedCount(),
                deleteResult.failedDishIds().size());
        return new RebuildResult(
                indexedCount,
                failedDishIds.size(),
                List.copyOf(failedDishIds),
                deleteResult.deletedCount(),
                deleteResult.failedDishIds().size(),
                deleteResult.failedDishIds()
        );
    }

    private DeleteResult deleteNonIndexableDishVectors() {
        List<Long> nonIndexableDishIds = documentRepository.findNonIndexableDishIds().stream()
                .filter(id -> id != null && id > 0)
                .distinct()
                .toList();
        if (nonIndexableDishIds.isEmpty()) {
            return new DeleteResult(0, List.of());
        }
        List<Long> failedDishIds = new ArrayList<>();
        int deletedCount = 0;
        int batchSize = Math.max(1, properties.getIndexingBatchSize());
        for (int offset = 0; offset < nonIndexableDishIds.size(); offset += batchSize) {
            List<Long> batch = nonIndexableDishIds.subList(offset, Math.min(offset + batchSize, nonIndexableDishIds.size()));
            try {
                vectorStore.deleteByDishIds(batch);
                deletedCount += batch.size();
            } catch (RuntimeException exception) {
                failedDishIds.addAll(batch);
                log.warn("Dish vector delete failed, dishIds={}", batch, exception);
            }
        }
        return new DeleteResult(deletedCount, List.copyOf(failedDishIds));
    }

    public RebuildPreview previewRebuildDishVectors() {
        return new RebuildPreview(documentRepository.countIndexableDishes());
    }

    public SyncResult syncDishVector(Long dishId) {
        if (dishId == null || dishId <= 0) {
            throw new IllegalArgumentException("dishId must be positive");
        }
        List<DishVectorDocument> documents = documentRepository.findIndexableDishById(dishId);
        if (documents.isEmpty()) {
            vectorStore.deleteByDishIds(List.of(dishId));
            log.info("Dish vector removed because dish is not indexable, dishId={}", dishId);
            return new SyncResult(dishId, false, true);
        }
        DishVectorDocument document = documents.get(0);
        indexService.indexDish(document);
        log.info("Dish vector synced, dishId={}", dishId);
        return new SyncResult(dishId, true, false);
    }

    public VectorStatus getDishVectorStatus() {
        int indexableCount = documentRepository.countIndexableDishes();
        int indexedCount = vectorStore.countIndexedDishVectors();
        return new VectorStatus(indexableCount, indexedCount, Math.max(0, indexableCount - indexedCount));
    }

    public record RebuildResult(
            int indexedCount,
            int failedCount,
            List<Long> failedDishIds,
            int deletedCount,
            int deleteFailedCount,
            List<Long> deleteFailedDishIds
    ) {
    }

    public record RebuildPreview(int indexableCount) {
    }

    public record SyncResult(Long dishId, boolean indexed, boolean deleted) {
    }

    public record VectorStatus(int indexableCount, int indexedCount, int pendingCount) {
    }

    private record DeleteResult(int deletedCount, List<Long> failedDishIds) {
    }
}

package com.eatnow.backend.vector;

import java.util.List;
import java.util.Set;
import java.util.LinkedHashSet;

public interface DishVectorStore {

    void upsert(DishVectorDocument document, String vectorText, double[] vector);

    default void upsertBatch(List<DishVectorIndexService.IndexedDishVector> vectors) {
        if (vectors == null || vectors.isEmpty()) {
            return;
        }
        for (DishVectorIndexService.IndexedDishVector vector : vectors) {
            upsert(vector.document(), vector.vectorText(), vector.vector());
        }
    }

    default void deleteByDishIds(List<Long> dishIds) {
    }

    default int countIndexedDishVectors() {
        return 0;
    }

    List<DishVectorSearchResult> search(double[] vector, int limit, Double minScore);

    default List<DishVectorSearchResult> search(
            double[] vector,
            int limit,
            Double minScore,
            List<Long> allowedDishIds
    ) {
        if (allowedDishIds == null || allowedDishIds.isEmpty()) {
            return search(vector, limit, minScore);
        }
        Set<Long> allowed = new LinkedHashSet<>(allowedDishIds);
        return search(vector, Math.max(limit, allowed.size()), minScore).stream()
                .filter(result -> result.dishId() != null && allowed.contains(result.dishId()))
                .limit(limit)
                .toList();
    }
}

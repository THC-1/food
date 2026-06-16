package com.eatnow.backend.vector;

import java.util.List;

public interface DishVectorDocumentRepository {

    List<DishVectorDocument> findIndexableDishes();

    default List<DishVectorDocument> findIndexableDishById(Long dishId) {
        if (dishId == null) {
            return List.of();
        }
        return findIndexableDishes().stream()
                .filter(document -> dishId.equals(document.dishId()))
                .toList();
    }

    default List<Long> findNonIndexableDishIds() {
        return List.of();
    }

    default int countIndexableDishes() {
        return findIndexableDishes().size();
    }
}

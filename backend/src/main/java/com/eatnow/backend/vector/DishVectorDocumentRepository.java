package com.eatnow.backend.vector;

import java.util.List;

public interface DishVectorDocumentRepository {

    List<DishVectorDocument> findIndexableDishes();

    default List<Long> findNonIndexableDishIds() {
        return List.of();
    }

    default int countIndexableDishes() {
        return findIndexableDishes().size();
    }
}

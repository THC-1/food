package com.eatnow.backend.vector;

import java.util.List;

public record DishVectorSearchResult(
        Long dishId,
        Double score,
        String dishName,
        String categoryName,
        List<String> tags,
        String vectorText
) {
}

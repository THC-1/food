package com.eatnow.backend.vector;

import java.util.List;

public record DishVectorDocument(
        Long dishId,
        Long categoryId,
        String dishName,
        String categoryName,
        String description,
        List<String> tags
) {
}

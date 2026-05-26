package com.eatnow.backend.vector;

import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;

@Component
public class DishVectorDocumentAssembler {

    public List<DishVectorDocument> assemble(List<DishVectorSourceRow> rows) {
        Map<Long, MutableDishVectorDocument> grouped = new LinkedHashMap<>();
        for (DishVectorSourceRow row : rows) {
            MutableDishVectorDocument document = grouped.computeIfAbsent(row.getDishId(), key ->
                    new MutableDishVectorDocument(
                            row.getDishId(),
                            row.getCategoryId(),
                            row.getDishName(),
                            row.getCategoryName(),
                            row.getDescription()
                    ));
            if (StringUtils.hasText(row.getTagName())) {
                document.tags.add(row.getTagName().trim());
            }
        }
        List<DishVectorDocument> documents = new ArrayList<>();
        for (MutableDishVectorDocument document : grouped.values()) {
            documents.add(document.toDocument());
        }
        return documents;
    }

    private static class MutableDishVectorDocument {

        private final Long dishId;
        private final Long categoryId;
        private final String dishName;
        private final String categoryName;
        private final String description;
        private final LinkedHashSet<String> tags = new LinkedHashSet<>();

        private MutableDishVectorDocument(
                Long dishId,
                Long categoryId,
                String dishName,
                String categoryName,
                String description
        ) {
            this.dishId = dishId;
            this.categoryId = categoryId;
            this.dishName = dishName;
            this.categoryName = categoryName;
            this.description = description;
        }

        private DishVectorDocument toDocument() {
            return new DishVectorDocument(dishId, categoryId, dishName, categoryName, description, List.copyOf(tags));
        }
    }
}

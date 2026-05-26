package com.eatnow.backend.vector;

import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import java.util.LinkedHashSet;
import java.util.List;

@Component
public class DishVectorTextBuilder {

    public String build(DishVectorDocument document) {
        StringBuilder builder = new StringBuilder();
        appendLine(builder, "菜品", document.dishName());
        appendLine(builder, "分类", document.categoryName());
        appendLine(builder, "描述", document.description());
        List<String> tags = normalizeTags(document.tags());
        if (!tags.isEmpty()) {
            appendLine(builder, "标签", String.join("、", tags));
        }
        return builder.toString().stripTrailing();
    }

    private void appendLine(StringBuilder builder, String label, String value) {
        if (!StringUtils.hasText(value)) {
            return;
        }
        builder.append(label).append("：").append(value.trim()).append('\n');
    }

    private List<String> normalizeTags(List<String> tags) {
        if (tags == null || tags.isEmpty()) {
            return List.of();
        }
        LinkedHashSet<String> normalized = new LinkedHashSet<>();
        for (String tag : tags) {
            if (StringUtils.hasText(tag)) {
                normalized.add(tag.trim());
            }
        }
        return List.copyOf(normalized);
    }
}

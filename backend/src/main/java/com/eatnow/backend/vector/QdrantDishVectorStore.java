package com.eatnow.backend.vector;

import com.eatnow.backend.config.VectorProperties;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import com.fasterxml.jackson.databind.JsonNode;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Component
public class QdrantDishVectorStore implements DishVectorStore {

    private final RestClient restClient;
    private final VectorProperties properties;

    public QdrantDishVectorStore(
            @Qualifier("qdrantRestClient") RestClient restClient,
            VectorProperties properties
    ) {
        this.restClient = restClient;
        this.properties = properties;
    }

    @Override
    public void upsert(DishVectorDocument document, String vectorText, double[] vector) {
        upsertBatch(List.of(new DishVectorIndexService.IndexedDishVector(document, vectorText, vector)));
    }

    @Override
    public void upsertBatch(List<DishVectorIndexService.IndexedDishVector> vectors) {
        if (vectors == null || vectors.isEmpty()) {
            return;
        }
        List<Map<String, Object>> points = new ArrayList<>();
        for (DishVectorIndexService.IndexedDishVector indexed : vectors) {
            points.add(toPoint(indexed));
        }

        Map<String, Object> body = new LinkedHashMap<>();
        body.put("points", points);

        restClient.put()
                .uri("/collections/{collectionName}/points?wait=true", properties.getQdrant().getCollectionName())
                .body(body)
                .retrieve()
                .toBodilessEntity();
    }

    @Override
    public void deleteByDishIds(List<Long> dishIds) {
        if (dishIds == null || dishIds.isEmpty()) {
            return;
        }
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("points", dishIds);

        restClient.post()
                .uri("/collections/{collectionName}/points/delete?wait=true", properties.getQdrant().getCollectionName())
                .body(body)
                .retrieve()
                .toBodilessEntity();
    }

    @Override
    public int countIndexedDishVectors() {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("exact", true);

        JsonNode root = restClient.post()
                .uri("/collections/{collectionName}/points/count", properties.getQdrant().getCollectionName())
                .body(body)
                .retrieve()
                .body(JsonNode.class);
        JsonNode count = root == null ? null : root.path("result").path("count");
        return count != null && count.canConvertToInt() ? count.asInt() : 0;
    }

    private Map<String, Object> toPoint(DishVectorIndexService.IndexedDishVector indexed) {
        DishVectorDocument document = indexed.document();
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("dishId", document.dishId());
        payload.put("categoryId", document.categoryId());
        payload.put("dishName", document.dishName());
        payload.put("categoryName", document.categoryName());
        payload.put("tags", document.tags());
        payload.put("vectorText", indexed.vectorText());

        Map<String, Object> point = new LinkedHashMap<>();
        point.put("id", document.dishId());
        point.put("vector", indexed.vector());
        point.put("payload", payload);
        return point;
    }

    @Override
    public List<DishVectorSearchResult> search(double[] vector, int limit, Double minScore) {
        return search(vector, limit, minScore, null);
    }

    @Override
    public List<DishVectorSearchResult> search(double[] vector, int limit, Double minScore, List<Long> allowedDishIds) {
        Map<String, Object> body = buildSearchBody(vector, limit, minScore, allowedDishIds);

        JsonNode root = restClient.post()
                .uri("/collections/{collectionName}/points/search", properties.getQdrant().getCollectionName())
                .body(body)
                .retrieve()
                .body(JsonNode.class);
        return parseSearchResults(root);
    }

    Map<String, Object> buildSearchBody(double[] vector, int limit, Double minScore, List<Long> allowedDishIds) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("vector", vector);
        body.put("limit", limit);
        body.put("with_payload", true);
        body.put("with_vector", false);
        if (minScore != null) {
            body.put("score_threshold", minScore);
        }
        if (allowedDishIds != null && !allowedDishIds.isEmpty()) {
            Map<String, Object> match = new LinkedHashMap<>();
            match.put("any", allowedDishIds);

            Map<String, Object> condition = new LinkedHashMap<>();
            condition.put("key", "dishId");
            condition.put("match", match);

            Map<String, Object> filter = new LinkedHashMap<>();
            filter.put("must", List.of(condition));
            body.put("filter", filter);
        }
        return body;
    }

    List<DishVectorSearchResult> parseSearchResults(JsonNode root) {
        JsonNode results = root == null ? null : root.path("result");
        if (results == null || !results.isArray()) {
            return List.of();
        }
        List<DishVectorSearchResult> parsed = new ArrayList<>();
        for (JsonNode item : results) {
            JsonNode payload = item.path("payload");
            List<String> tags = new ArrayList<>();
            JsonNode tagNode = payload.path("tags");
            if (tagNode.isArray()) {
                for (JsonNode tag : tagNode) {
                    if (tag.isTextual()) {
                        tags.add(tag.asText());
                    }
                }
            }
            Long dishId = payload.path("dishId").canConvertToLong()
                    ? payload.path("dishId").asLong()
                    : idAsLong(item.path("id"));
            parsed.add(new DishVectorSearchResult(
                    dishId,
                    item.path("score").isNumber() ? item.path("score").asDouble() : null,
                    textOrNull(payload.path("dishName")),
                    textOrNull(payload.path("categoryName")),
                    tags,
                    textOrNull(payload.path("vectorText"))
            ));
        }
        return parsed;
    }

    private Long idAsLong(JsonNode id) {
        if (id != null && id.canConvertToLong()) {
            return id.asLong();
        }
        return null;
    }

    private String textOrNull(JsonNode node) {
        if (node != null && node.isTextual()) {
            return node.asText();
        }
        return null;
    }
}

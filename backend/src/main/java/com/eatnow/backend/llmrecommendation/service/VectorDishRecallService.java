package com.eatnow.backend.llmrecommendation.service;

import com.eatnow.backend.config.VectorProperties;
import com.eatnow.backend.vector.DishVectorSearchResult;
import com.eatnow.backend.vector.DishVectorStore;
import com.eatnow.backend.vector.EmbeddingClient;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

@Service
@RequiredArgsConstructor
@Slf4j
public class VectorDishRecallService {

    private final EmbeddingClient embeddingClient;
    private final DishVectorStore vectorStore;
    private final VectorProperties properties;

    public List<RecalledDish> recall(String semanticQueryText, List<Long> allowedDishIds) {
        return recallWithDiagnostics(semanticQueryText, allowedDishIds).dishes();
    }

    public RecallResult recallWithDiagnostics(String semanticQueryText, List<Long> allowedDishIds) {
        if (!StringUtils.hasText(semanticQueryText)) {
            return RecallResult.success(List.of());
        }

        List<Long> normalizedAllowedDishIds = normalizeAllowedDishIds(allowedDishIds);
        if (normalizedAllowedDishIds != null && normalizedAllowedDishIds.isEmpty()) {
            return RecallResult.success(List.of());
        }

        int topK = Math.max(1, properties.getSearchTopK());
        Double minScore = properties.getMinScore() == null ? null : properties.getMinScore().doubleValue();
        double[] queryVector;
        try {
            queryVector = embeddingClient.embed(semanticQueryText);
        } catch (RuntimeException exception) {
            log.warn("Vector recall embedding failed, queryLength={}", semanticQueryText.length(), exception);
            if (properties.isFallbackToSqlOnFailure()) {
                return RecallResult.fallback("embedding_failed");
            }
            throw exception;
        }

        List<DishVectorSearchResult> results;
        try {
            if (normalizedAllowedDishIds == null) {
                results = vectorStore.search(queryVector, topK, minScore);
            } else if (normalizedAllowedDishIds.size() <= properties.getFilteredCandidateLimit()) {
                results = vectorStore.search(queryVector, topK, minScore, normalizedAllowedDishIds);
            } else {
                int expandedLimit = Math.max(topK, properties.getFilteredCandidateLimit());
                Set<Long> allowedSet = new LinkedHashSet<>(normalizedAllowedDishIds);
                results = vectorStore.search(queryVector, expandedLimit, minScore).stream()
                        .filter(result -> result.dishId() != null && allowedSet.contains(result.dishId()))
                        .limit(topK)
                        .toList();
            }
        } catch (RuntimeException exception) {
            log.warn("Vector recall Qdrant search failed, allowedDishCount={}, topK={}",
                    normalizedAllowedDishIds == null ? null : normalizedAllowedDishIds.size(),
                    topK,
                    exception);
            if (properties.isFallbackToSqlOnFailure()) {
                return RecallResult.fallback("qdrant_search_failed");
            }
            throw exception;
        }

        List<RecalledDish> recalled = results.stream()
                .filter(result -> result.dishId() != null)
                .limit(topK)
                .map(result -> new RecalledDish(result.dishId(), result.score()))
                .toList();
        return RecallResult.success(recalled);
    }

    private List<Long> normalizeAllowedDishIds(List<Long> allowedDishIds) {
        if (allowedDishIds == null) {
            return null;
        }
        LinkedHashSet<Long> uniqueIds = new LinkedHashSet<>();
        for (Long id : allowedDishIds) {
            if (id != null && id > 0) {
                uniqueIds.add(id);
            }
        }
        return List.copyOf(uniqueIds);
    }

    public record RecalledDish(Long dishId, Double score) {
    }

    public record RecallResult(List<RecalledDish> dishes, boolean fallbackUsed, String fallbackReason) {

        private static RecallResult success(List<RecalledDish> dishes) {
            return new RecallResult(dishes, false, null);
        }

        private static RecallResult fallback(String reason) {
            return new RecallResult(List.of(), true, reason);
        }
    }
}

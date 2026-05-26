package com.eatnow.backend.vector;

import com.eatnow.backend.config.VectorProperties;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
@Slf4j
public class DishVectorSearchService {

    private final EmbeddingClient embeddingClient;
    private final DishVectorStore vectorStore;
    private final VectorProperties properties;

    public List<DishVectorSearchResult> search(String query, Integer limit) {
        int effectiveLimit = limit == null ? properties.getSearchTopK() : limit;
        Double minScore = properties.getMinScore() == null ? null : properties.getMinScore().doubleValue();
        try {
            double[] queryVector = embeddingClient.embed(query);
            return vectorStore.search(queryVector, effectiveLimit, minScore);
        } catch (RuntimeException exception) {
            log.warn("Dev vector search failed, queryLength={}, limit={}",
                    query == null ? null : query.length(),
                    effectiveLimit,
                    exception);
            throw exception;
        }
    }
}

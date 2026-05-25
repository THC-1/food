package com.eatnow.backend.vector;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

@Service
@RequiredArgsConstructor
public class DishVectorIndexService {

    private final DishVectorTextBuilder textBuilder;
    private final EmbeddingClient embeddingClient;
    private final DishVectorStore vectorStore;

    public void indexDish(DishVectorDocument document) {
        String vectorText = textBuilder.build(document);
        double[] vector = embeddingClient.embed(vectorText);
        vectorStore.upsert(document, vectorText, vector);
    }

    public void indexDishes(List<DishVectorDocument> documents) {
        if (documents == null || documents.isEmpty()) {
            return;
        }
        List<String> vectorTexts = documents.stream()
                .map(textBuilder::build)
                .toList();
        List<double[]> vectors = embeddingClient.embedBatch(vectorTexts);
        if (vectors.size() != documents.size()) {
            throw new IllegalStateException("Embedding vector count is " + vectors.size()
                    + " but expected " + documents.size());
        }
        List<IndexedDishVector> indexed = new ArrayList<>();
        for (int index = 0; index < documents.size(); index++) {
            indexed.add(new IndexedDishVector(documents.get(index), vectorTexts.get(index), vectors.get(index)));
        }
        vectorStore.upsertBatch(indexed);
    }

    public record IndexedDishVector(DishVectorDocument document, String vectorText, double[] vector) {
    }
}

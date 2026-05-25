package com.eatnow.backend.vector;

import java.util.List;

public interface EmbeddingClient {

    double[] embed(String input);

    default List<double[]> embedBatch(List<String> inputs) {
        if (inputs == null || inputs.isEmpty()) {
            return List.of();
        }
        return inputs.stream()
                .map(this::embed)
                .toList();
    }
}

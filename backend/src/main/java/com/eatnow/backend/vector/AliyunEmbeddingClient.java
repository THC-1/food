package com.eatnow.backend.vector;

import com.eatnow.backend.config.EmbeddingProperties;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.client.RestClient;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Component
public class AliyunEmbeddingClient implements EmbeddingClient {

    private final RestClient restClient;
    private final EmbeddingProperties properties;
    private final ObjectMapper objectMapper = new ObjectMapper();

    public AliyunEmbeddingClient(
            @Qualifier("embeddingRestClient") RestClient restClient,
            EmbeddingProperties properties
    ) {
        this.restClient = restClient;
        this.properties = properties;
    }

    @Override
    public double[] embed(String input) {
        List<double[]> vectors = embedBatch(List.of(input));
        if (vectors.isEmpty()) {
            throw new IllegalStateException("Embedding response does not contain vectors");
        }
        return vectors.get(0);
    }

    @Override
    public List<double[]> embedBatch(List<String> inputs) {
        validateConfig();
        if (inputs == null || inputs.isEmpty()) {
            return List.of();
        }
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("model", properties.getModel());
        body.put("input", inputs.size() == 1 ? inputs.get(0) : inputs);
        body.put("dimensions", properties.getVectorSize());

        String responseBody = restClient.post()
                .uri("/embeddings")
                .body(body)
                .retrieve()
                .body(String.class);
        return parseEmbeddingBatchResponse(responseBody, inputs.size());
    }

    double[] parseEmbeddingResponse(String responseBody) {
        List<double[]> vectors = parseEmbeddingBatchResponse(responseBody, 1);
        if (vectors.isEmpty()) {
            throw new IllegalStateException("Embedding response does not contain vectors");
        }
        return vectors.get(0);
    }

    List<double[]> parseEmbeddingBatchResponse(String responseBody, int expectedCount) {
        if (!StringUtils.hasText(responseBody)) {
            throw new IllegalStateException("Embedding response is empty");
        }
        JsonNode root;
        try {
            root = objectMapper.readTree(responseBody);
        } catch (JsonProcessingException exception) {
            throw new IllegalStateException("Embedding response is not valid JSON", exception);
        }
        JsonNode data = root.path("data");
        if (!data.isArray()) {
            throw new IllegalStateException("Embedding response does not contain data array");
        }
        if (data.size() != expectedCount) {
            throw new IllegalStateException("Embedding response vector count is " + data.size()
                    + " but expected " + expectedCount);
        }
        List<double[]> vectors = new ArrayList<>();
        for (int itemIndex = 0; itemIndex < data.size(); itemIndex++) {
            JsonNode embedding = data.path(itemIndex).path("embedding");
            if (!embedding.isArray()) {
                throw new IllegalStateException("Embedding response does not contain data[" + itemIndex + "].embedding");
            }
            if (embedding.size() != properties.getVectorSize()) {
                throw new IllegalStateException("Embedding vector size is " + embedding.size()
                        + " but expected " + properties.getVectorSize());
            }
            double[] vector = new double[embedding.size()];
            for (int index = 0; index < embedding.size(); index++) {
                vector[index] = embedding.get(index).asDouble();
            }
            vectors.add(vector);
        }
        return vectors;
    }

    private void validateConfig() {
        if (!StringUtils.hasText(properties.getApiKey())) {
            throw new IllegalStateException("Embedding apiKey is not configured");
        }
        if (!StringUtils.hasText(properties.getModel())) {
            throw new IllegalStateException("Embedding model is not configured");
        }
        if (!StringUtils.hasText(properties.getBaseUrl())) {
            throw new IllegalStateException("Embedding baseUrl is not configured");
        }
    }
}

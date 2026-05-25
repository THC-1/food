package com.eatnow.backend.config;

import com.fasterxml.jackson.databind.JsonNode;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.util.LinkedHashMap;
import java.util.Map;

@Component
public class HttpQdrantCollectionClient implements QdrantCollectionClient {

    private final RestClient restClient;

    public HttpQdrantCollectionClient(@Qualifier("qdrantRestClient") RestClient restClient) {
        this.restClient = restClient;
    }

    @Override
    public boolean collectionExists(String collectionName) {
        JsonNode root = restClient.get()
                .uri("/collections/{collectionName}/exists", collectionName)
                .retrieve()
                .body(JsonNode.class);
        return root != null && root.path("result").path("exists").asBoolean(false);
    }

    @Override
    public CollectionVectorConfig getCollectionVectorConfig(String collectionName) {
        JsonNode root = restClient.get()
                .uri("/collections/{collectionName}", collectionName)
                .retrieve()
                .body(JsonNode.class);
        JsonNode vectors = root == null
                ? null
                : root.path("result").path("config").path("params").path("vectors");
        if (vectors == null || !vectors.isObject()) {
            throw new IllegalStateException("Qdrant collection " + collectionName + " does not expose vector config");
        }
        JsonNode params = vectors.has("size") ? vectors : vectors.path("default");
        if (!params.has("size") || !params.has("distance")) {
            throw new IllegalStateException("Qdrant collection " + collectionName + " does not use a default dense vector");
        }
        return new CollectionVectorConfig(params.path("size").asInt(), params.path("distance").asText());
    }

    @Override
    public void createCollection(String collectionName, int vectorSize, String distance) {
        Map<String, Object> vectorParams = new LinkedHashMap<>();
        vectorParams.put("size", vectorSize);
        vectorParams.put("distance", distance);

        Map<String, Object> body = new LinkedHashMap<>();
        body.put("vectors", vectorParams);

        restClient.put()
                .uri("/collections/{collectionName}", collectionName)
                .body(body)
                .retrieve()
                .toBodilessEntity();
    }
}

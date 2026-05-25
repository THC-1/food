package com.eatnow.backend.config;

public interface QdrantCollectionClient {

    boolean collectionExists(String collectionName);

    CollectionVectorConfig getCollectionVectorConfig(String collectionName);

    void createCollection(String collectionName, int vectorSize, String distance);

    record CollectionVectorConfig(int size, String distance) {
    }
}

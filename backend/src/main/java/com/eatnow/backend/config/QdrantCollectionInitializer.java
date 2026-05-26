package com.eatnow.backend.config;

import lombok.RequiredArgsConstructor;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class QdrantCollectionInitializer implements ApplicationRunner {

    private final VectorProperties properties;
    private final QdrantCollectionClient qdrantCollectionClient;

    @Override
    public void run(ApplicationArguments args) {
        run();
    }

    void run() {
        if (!properties.isEnabled()) {
            return;
        }

        VectorProperties.Qdrant qdrant = properties.getQdrant();
        String collectionName = qdrant.getCollectionName();
        if (!qdrantCollectionClient.collectionExists(collectionName)) {
            if (!qdrant.isAutoCreateCollection()) {
                throw new IllegalStateException("Qdrant collection " + collectionName + " does not exist");
            }
            qdrantCollectionClient.createCollection(collectionName, qdrant.getVectorSize(), qdrant.getDistance());
            return;
        }

        QdrantCollectionClient.CollectionVectorConfig actual =
                qdrantCollectionClient.getCollectionVectorConfig(collectionName);
        if (actual.size() != qdrant.getVectorSize()) {
            throw new IllegalStateException("Qdrant collection " + collectionName
                    + " vector size is " + actual.size()
                    + " but expected " + qdrant.getVectorSize());
        }
        if (!qdrant.getDistance().equalsIgnoreCase(actual.distance())) {
            throw new IllegalStateException("Qdrant collection " + collectionName
                    + " distance is " + actual.distance()
                    + " but expected " + qdrant.getDistance());
        }
    }
}

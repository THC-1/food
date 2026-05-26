package com.eatnow.backend.config;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
@Slf4j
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
        Boolean collectionExists = qdrantCollectionExists(collectionName);
        if (collectionExists == null) {
            return;
        }
        if (!collectionExists) {
            if (!qdrant.isAutoCreateCollection()) {
                throw new IllegalStateException("Qdrant collection " + collectionName + " does not exist");
            }
            if (!createQdrantCollection(collectionName, qdrant.getVectorSize(), qdrant.getDistance())) {
                return;
            }
            return;
        }

        QdrantCollectionClient.CollectionVectorConfig actual = qdrantCollectionConfig(collectionName);
        if (actual == null) {
            return;
        }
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

    private Boolean qdrantCollectionExists(String collectionName) {
        try {
            return qdrantCollectionClient.collectionExists(collectionName);
        } catch (RuntimeException exception) {
            return handleUnavailableQdrant("check collection " + collectionName, exception)
                    ? null
                    : throwUnavailableQdrant(exception);
        }
    }

    private boolean createQdrantCollection(String collectionName, int vectorSize, String distance) {
        try {
            qdrantCollectionClient.createCollection(collectionName, vectorSize, distance);
            return true;
        } catch (RuntimeException exception) {
            if (handleUnavailableQdrant("create collection " + collectionName, exception)) {
                return false;
            }
            throw exception;
        }
    }

    private QdrantCollectionClient.CollectionVectorConfig qdrantCollectionConfig(String collectionName) {
        try {
            return qdrantCollectionClient.getCollectionVectorConfig(collectionName);
        } catch (RuntimeException exception) {
            return handleUnavailableQdrant("read collection " + collectionName + " vector config", exception)
                    ? null
                    : throwUnavailableQdrant(exception);
        }
    }

    private boolean handleUnavailableQdrant(String operation, RuntimeException exception) {
        if (!properties.isFallbackToSqlOnFailure()) {
            return false;
        }
        log.warn(
                "Qdrant {} failed during startup; continuing with SQL fallback: {}",
                operation,
                exception.getMessage()
        );
        return true;
    }

    private <T> T throwUnavailableQdrant(RuntimeException exception) {
        throw exception;
    }
}

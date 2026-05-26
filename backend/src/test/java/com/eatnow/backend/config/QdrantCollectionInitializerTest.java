package com.eatnow.backend.config;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class QdrantCollectionInitializerTest {

    @Test
    void disabledVectorConfigSkipsQdrantCollectionCheck() {
        VectorProperties properties = new VectorProperties();
        properties.setEnabled(false);
        RecordingQdrantCollectionClient client = new RecordingQdrantCollectionClient(false, null);

        new QdrantCollectionInitializer(properties, client).run();

        assertThatCode(client::assertNoCalls).doesNotThrowAnyException();
    }

    @Test
    void missingCollectionIsCreatedWhenAutoCreateIsEnabled() {
        VectorProperties properties = enabledVectorProperties();
        RecordingQdrantCollectionClient client = new RecordingQdrantCollectionClient(false, null);

        new QdrantCollectionInitializer(properties, client).run();

        client.assertCreated("eatnow_dishes", 1024, "Cosine");
    }

    @Test
    void existingCollectionWithMatchingVectorConfigPassesValidation() {
        VectorProperties properties = enabledVectorProperties();
        RecordingQdrantCollectionClient client = new RecordingQdrantCollectionClient(
                true,
                new QdrantCollectionClient.CollectionVectorConfig(1024, "Cosine")
        );

        assertThatCode(() -> new QdrantCollectionInitializer(properties, client).run())
                .doesNotThrowAnyException();
    }

    @Test
    void existingCollectionWithDifferentVectorSizeFailsValidation() {
        VectorProperties properties = enabledVectorProperties();
        RecordingQdrantCollectionClient client = new RecordingQdrantCollectionClient(
                true,
                new QdrantCollectionClient.CollectionVectorConfig(1536, "Cosine")
        );

        assertThatThrownBy(() -> new QdrantCollectionInitializer(properties, client).run())
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("vector size");
    }

    @Test
    void unavailableQdrantDoesNotFailStartupWhenSqlFallbackIsEnabled() {
        VectorProperties properties = enabledVectorProperties();
        properties.setFallbackToSqlOnFailure(true);
        QdrantCollectionClient client = new FailingQdrantCollectionClient();

        assertThatCode(() -> new QdrantCollectionInitializer(properties, client).run())
                .doesNotThrowAnyException();
    }

    private VectorProperties enabledVectorProperties() {
        VectorProperties properties = new VectorProperties();
        properties.setEnabled(true);
        return properties;
    }

    private static class RecordingQdrantCollectionClient implements QdrantCollectionClient {

        private final boolean exists;
        private final CollectionVectorConfig vectorConfig;
        private boolean existsCalled;
        private boolean detailCalled;
        private String createdCollectionName;
        private Integer createdVectorSize;
        private String createdDistance;

        private RecordingQdrantCollectionClient(boolean exists, CollectionVectorConfig vectorConfig) {
            this.exists = exists;
            this.vectorConfig = vectorConfig;
        }

        @Override
        public boolean collectionExists(String collectionName) {
            existsCalled = true;
            return exists;
        }

        @Override
        public CollectionVectorConfig getCollectionVectorConfig(String collectionName) {
            detailCalled = true;
            return vectorConfig;
        }

        @Override
        public void createCollection(String collectionName, int vectorSize, String distance) {
            createdCollectionName = collectionName;
            createdVectorSize = vectorSize;
            createdDistance = distance;
        }

        private void assertNoCalls() {
            if (existsCalled || detailCalled || createdCollectionName != null) {
                throw new AssertionError("Expected no Qdrant calls");
            }
        }

        private void assertCreated(String collectionName, int vectorSize, String distance) {
            if (!existsCalled) {
                throw new AssertionError("Expected collection existence check");
            }
            if (!collectionName.equals(createdCollectionName)) {
                throw new AssertionError("Expected collection " + collectionName + " to be created");
            }
            if (!Integer.valueOf(vectorSize).equals(createdVectorSize)) {
                throw new AssertionError("Expected vector size " + vectorSize);
            }
            if (!distance.equals(createdDistance)) {
                throw new AssertionError("Expected distance " + distance);
            }
        }
    }

    private static class FailingQdrantCollectionClient implements QdrantCollectionClient {

        @Override
        public boolean collectionExists(String collectionName) {
            throw new IllegalStateException("qdrant unavailable");
        }

        @Override
        public CollectionVectorConfig getCollectionVectorConfig(String collectionName) {
            throw new IllegalStateException("qdrant unavailable");
        }

        @Override
        public void createCollection(String collectionName, int vectorSize, String distance) {
            throw new IllegalStateException("qdrant unavailable");
        }
    }
}

package com.eatnow.backend.vector;

import com.eatnow.backend.config.VectorProperties;
import org.junit.jupiter.api.Test;
import org.springframework.web.client.RestClient;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class QdrantDishVectorStoreTest {

    @Test
    void buildSearchBodyAddsAllowedDishIdPayloadFilter() {
        QdrantDishVectorStore store = new QdrantDishVectorStore(RestClient.create(), new VectorProperties());

        Map<String, Object> body = store.buildSearchBody(new double[]{0.1, 0.2}, 5, 0.4, List.of(7L, 9L));

        assertThat(body).containsEntry("limit", 5);
        assertThat(body).containsEntry("score_threshold", 0.4);
        assertThat(body).containsKey("filter");
        assertThat(body.get("filter").toString()).contains("dishId", "7", "9");
    }

    @Test
    void buildSearchBodyOmitsFilterWhenAllowedDishIdsAreEmpty() {
        QdrantDishVectorStore store = new QdrantDishVectorStore(RestClient.create(), new VectorProperties());

        Map<String, Object> body = store.buildSearchBody(new double[]{0.1, 0.2}, 5, null, List.of());

        assertThat(body).doesNotContainKey("filter");
    }
}

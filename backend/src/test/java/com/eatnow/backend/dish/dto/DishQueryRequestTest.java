package com.eatnow.backend.dish.dto;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class DishQueryRequestTest {

    @Test
    void supportsHomepageSortAndExcludeIdParameters() {
        DishQueryRequest query = new DishQueryRequest();

        query.setSort("random");
        query.setExcludeId(42L);

        assertThat(query.getSort()).isEqualTo("random");
        assertThat(query.getExcludeId()).isEqualTo(42L);
    }
}

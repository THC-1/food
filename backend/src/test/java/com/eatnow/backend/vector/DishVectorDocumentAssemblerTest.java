package com.eatnow.backend.vector;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class DishVectorDocumentAssemblerTest {

    @Test
    void groupsRowsIntoDocumentsAndDeduplicatesTags() {
        List<DishVectorSourceRow> rows = List.of(
                new DishVectorSourceRow(1L, 10L, "番茄牛腩面", "面食", "番茄汤底", "热汤"),
                new DishVectorSourceRow(1L, 10L, "番茄牛腩面", "面食", "番茄汤底", "牛肉"),
                new DishVectorSourceRow(1L, 10L, "番茄牛腩面", "面食", "番茄汤底", "热汤"),
                new DishVectorSourceRow(2L, null, "鸡蛋羹", null, null, null)
        );

        List<DishVectorDocument> documents = new DishVectorDocumentAssembler().assemble(rows);

        assertThat(documents).containsExactly(
                new DishVectorDocument(1L, 10L, "番茄牛腩面", "面食", "番茄汤底", List.of("热汤", "牛肉")),
                new DishVectorDocument(2L, null, "鸡蛋羹", null, null, List.of())
        );
    }
}

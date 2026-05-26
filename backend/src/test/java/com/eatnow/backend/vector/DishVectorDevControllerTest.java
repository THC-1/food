package com.eatnow.backend.vector;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class DishVectorDevControllerTest {

    @Test
    void searchDelegatesToSearchService() {
        DishVectorSearchService searchService = mock(DishVectorSearchService.class);
        DishVectorDevController controller = new DishVectorDevController(searchService);
        List<DishVectorSearchResult> results = List.of(
                new DishVectorSearchResult(1L, 0.86, "dish", "category", List.of("tag"), "warm soup")
        );
        when(searchService.search("warm soup", 10)).thenReturn(results);

        assertThat(controller.search("warm soup", 10).getData()).isSameAs(results);
        verify(searchService).search("warm soup", 10);
    }
}

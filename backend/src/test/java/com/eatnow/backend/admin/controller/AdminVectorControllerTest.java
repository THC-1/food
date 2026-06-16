package com.eatnow.backend.admin.controller;

import com.eatnow.backend.vector.DishVectorSyncService;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class AdminVectorControllerTest {

    private final DishVectorSyncService syncService = mock(DishVectorSyncService.class);
    private final AdminVectorController controller = new AdminVectorController(syncService);

    @Test
    void rebuildDelegatesToSyncService() {
        DishVectorSyncService.RebuildResult result =
                new DishVectorSyncService.RebuildResult(12, 0, List.of(), 0, 0, List.of());
        when(syncService.rebuildDishVectors()).thenReturn(result);

        assertThat(controller.rebuildDishVectors().getData()).isSameAs(result);
        verify(syncService).rebuildDishVectors();
    }

    @Test
    void previewDelegatesToSyncService() {
        DishVectorSyncService.RebuildPreview preview = new DishVectorSyncService.RebuildPreview(8);
        when(syncService.previewRebuildDishVectors()).thenReturn(preview);

        assertThat(controller.previewDishVectorRebuild().getData()).isSameAs(preview);
        verify(syncService).previewRebuildDishVectors();
    }

    @Test
    void statusDelegatesToSyncService() {
        DishVectorSyncService.VectorStatus status = new DishVectorSyncService.VectorStatus(8, 6, 2);
        when(syncService.getDishVectorStatus()).thenReturn(status);

        assertThat(controller.getDishVectorStatus().getData()).isSameAs(status);
        verify(syncService).getDishVectorStatus();
    }
}

package com.eatnow.backend.file.rustfsdev;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class RustFsMigrationUpdatePlanServiceTest {

    @Test
    void planBuildsReplacementMappingsForLocalUploadVariants() {
        RustFsMigrationPreviewService previewService = mock(RustFsMigrationPreviewService.class);
        when(previewService.preview()).thenReturn(new RustFsMigrationPreviewVo(
                3,
                1,
                1,
                1,
                0,
                0,
                0,
                0,
                List.of(new RustFsMigrationCandidateVo(
                        "/uploads/dish/20260615/noodle.png",
                        "dish/20260615/noodle.png",
                        "D:/uploads/dish/20260615/noodle.png",
                        11,
                        3,
                        List.of("dish.cover_image_url", "dish_image.image_url")
                )),
                List.of(),
                List.of(),
                List.of(),
                List.of()
        ));
        RustFsDevProperties properties = new RustFsDevProperties();
        RustFsMigrationUpdatePlanService service = new RustFsMigrationUpdatePlanService(previewService, properties);

        RustFsMigrationUpdatePlanVo result = service.plan();

        assertThat(result.getBackupTableName()).isEqualTo("image_url_migration_backup");
        assertThat(result.getMappingCount()).isEqualTo(1);
        assertThat(result.getTotalReferenceCount()).isEqualTo(3);
        assertThat(result.getMappings()).hasSize(1);
        RustFsMigrationUpdateMappingVo mapping = result.getMappings().get(0);
        assertThat(mapping.getNormalizedOldUrl()).isEqualTo("/uploads/dish/20260615/noodle.png");
        assertThat(mapping.getOldUrlVariants()).containsExactly(
                "/uploads/dish/20260615/noodle.png",
                "http://localhost:8080/uploads/dish/20260615/noodle.png"
        );
        assertThat(mapping.getNewUrl()).isEqualTo("/api/v1/assets/preview/dish/20260615/noodle.png");
        assertThat(mapping.getObjectKey()).isEqualTo("dish/20260615/noodle.png");
        assertThat(mapping.getSourceFields()).containsExactly("dish.cover_image_url", "dish_image.image_url");
    }
}

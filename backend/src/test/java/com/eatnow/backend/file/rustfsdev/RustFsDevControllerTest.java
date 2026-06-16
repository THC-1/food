package com.eatnow.backend.file.rustfsdev;

import org.junit.jupiter.api.Test;
import org.springframework.core.io.InputStreamResource;
import org.springframework.http.ResponseEntity;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.web.servlet.HandlerMapping;

import java.io.ByteArrayInputStream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class RustFsDevControllerTest {

    private final RustFsDevImageService imageService = mock(RustFsDevImageService.class);
    private final RustFsMigrationPreviewService migrationPreviewService = mock(RustFsMigrationPreviewService.class);
    private final RustFsMigrationSampleUploadService migrationSampleUploadService = mock(RustFsMigrationSampleUploadService.class);
    private final RustFsMigrationUpdatePlanService migrationUpdatePlanService = mock(RustFsMigrationUpdatePlanService.class);
    private final RustFsMigrationBackupService migrationBackupService = mock(RustFsMigrationBackupService.class);
    private final RustFsMigrationApplyService migrationApplyService = mock(RustFsMigrationApplyService.class);
    private final RustFsMigrationRollbackService migrationRollbackService = mock(RustFsMigrationRollbackService.class);
    private final RustFsPreviewPathPromotionService previewPathPromotionService = mock(RustFsPreviewPathPromotionService.class);
    private final RustFsDevController controller = new RustFsDevController(
            imageService,
            migrationPreviewService,
            migrationSampleUploadService,
            migrationUpdatePlanService,
            migrationBackupService,
            migrationApplyService,
            migrationRollbackService,
            previewPathPromotionService
    );

    @Test
    void uploadImageReturnsServiceResult() {
        MockMultipartFile file = new MockMultipartFile("file", "dish.png", "image/png", "image-bytes".getBytes());
        RustFsDevUploadImageVo result = new RustFsDevUploadImageVo(
                "chidian-assets",
                "dish/20260615/example.png",
                "/api/v1/dev/rustfs/preview/dish/20260615/example.png",
                "image/png",
                11
        );
        when(imageService.uploadImage(file, "dish")).thenReturn(result);

        assertThat(controller.uploadImage(file, "dish").getData()).isSameAs(result);
        verify(imageService).uploadImage(file, "dish");
    }

    @Test
    void previewStreamsImageObject() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setAttribute(
                HandlerMapping.PATH_WITHIN_HANDLER_MAPPING_ATTRIBUTE,
                "/api/v1/dev/rustfs/preview/dish/20260615/example.png"
        );
        when(imageService.preview("dish/20260615/example.png"))
                .thenReturn(new RustFsDevImageObject(
                        "dish/20260615/example.png",
                        "image/png",
                        11,
                        new ByteArrayInputStream("image-bytes".getBytes())
                ));

        ResponseEntity<InputStreamResource> response = controller.preview(request);

        assertThat(response.getHeaders().getContentType().toString()).isEqualTo("image/png");
        assertThat(response.getHeaders().getContentLength()).isEqualTo(11);
        assertThat(response.getBody().getInputStream().readAllBytes()).isEqualTo("image-bytes".getBytes());
        verify(imageService).preview("dish/20260615/example.png");
    }

    @Test
    void previewDecodesUrlEncodedObjectKey() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setAttribute(
                HandlerMapping.PATH_WITHIN_HANDLER_MAPPING_ATTRIBUTE,
                "/api/v1/dev/rustfs/preview/dish/20260506/%E7%89%9B%E8%82%89%E8%83%BD%E9%87%8F%E7%A2%97.png"
        );
        when(imageService.preview("dish/20260506/牛肉能量碗.png"))
                .thenReturn(new RustFsDevImageObject(
                        "dish/20260506/牛肉能量碗.png",
                        "image/png",
                        11,
                        new ByteArrayInputStream("image-bytes".getBytes())
                ));

        ResponseEntity<InputStreamResource> response = controller.preview(request);

        assertThat(response.getHeaders().getContentType().toString()).isEqualTo("image/png");
        verify(imageService).preview("dish/20260506/牛肉能量碗.png");
    }

    @Test
    void migrationPreviewReturnsServiceResult() {
        RustFsMigrationPreviewVo result = new RustFsMigrationPreviewVo(
                1,
                1,
                1,
                1,
                0,
                0,
                0,
                0,
                java.util.List.of(),
                java.util.List.of(),
                java.util.List.of(),
                java.util.List.of(),
                java.util.List.of()
        );
        when(migrationPreviewService.preview()).thenReturn(result);

        assertThat(controller.migrationPreview().getData()).isSameAs(result);
        verify(migrationPreviewService).preview();
    }

    @Test
    void migrationUpdatePlanReturnsServiceResult() {
        RustFsMigrationUpdatePlanVo result = new RustFsMigrationUpdatePlanVo(
                "image_url_migration_backup",
                1,
                2,
                java.util.List.of("dish.cover_image_url"),
                java.util.List.of()
        );
        when(migrationUpdatePlanService.plan()).thenReturn(result);

        assertThat(controller.migrationUpdatePlan().getData()).isSameAs(result);
        verify(migrationUpdatePlanService).plan();
    }

    @Test
    void migrationBackupReturnsServiceResult() {
        RustFsMigrationBackupVo result = new RustFsMigrationBackupVo(
                "image_url_migration_backup",
                3,
                29,
                "created"
        );
        when(migrationBackupService.backup()).thenReturn(result);

        assertThat(controller.migrationBackup().getData()).isSameAs(result);
        verify(migrationBackupService).backup();
    }

    @Test
    void migrationApplyReturnsServiceResult() {
        RustFsMigrationApplyVo result = new RustFsMigrationApplyVo(
                new RustFsMigrationBackupVo("image_url_migration_backup", 0, 29, "backup"),
                1,
                3,
                java.util.List.of()
        );
        when(migrationApplyService.apply()).thenReturn(result);

        assertThat(controller.migrationApply().getData()).isSameAs(result);
        verify(migrationApplyService).apply();
    }

    @Test
    void migrationRollbackReturnsServiceResult() {
        RustFsMigrationRollbackVo result = new RustFsMigrationRollbackVo(
                "image_url_migration_backup",
                29,
                8,
                java.util.List.of()
        );
        when(migrationRollbackService.rollback()).thenReturn(result);

        assertThat(controller.migrationRollback().getData()).isSameAs(result);
        verify(migrationRollbackService).rollback();
    }

    @Test
    void promotePreviewPathReturnsServiceResult() {
        RustFsPreviewPathPromotionVo result = new RustFsPreviewPathPromotionVo(
                "/api/v1/dev/rustfs/preview",
                "/api/v1/assets/preview",
                29,
                java.util.List.of()
        );
        when(previewPathPromotionService.promote()).thenReturn(result);

        assertThat(controller.promotePreviewPath().getData()).isSameAs(result);
        verify(previewPathPromotionService).promote();
    }

    @Test
    void migrationSampleUploadReturnsServiceResult() {
        RustFsMigrationSampleUploadVo result = new RustFsMigrationSampleUploadVo(
                1,
                1,
                0,
                2,
                java.util.List.of()
        );
        when(migrationSampleUploadService.uploadSample(1)).thenReturn(result);

        assertThat(controller.migrationSampleUpload(1).getData()).isSameAs(result);
        verify(migrationSampleUploadService).uploadSample(1);
    }

    @Test
    void migrationUploadAllReturnsServiceResult() {
        RustFsMigrationSampleUploadVo result = new RustFsMigrationSampleUploadVo(
                2,
                2,
                0,
                0,
                java.util.List.of()
        );
        when(migrationSampleUploadService.uploadAll()).thenReturn(result);

        assertThat(controller.migrationUploadAll().getData()).isSameAs(result);
        verify(migrationSampleUploadService).uploadAll();
    }
}

package com.eatnow.backend.file.rustfsdev;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class RustFsMigrationApplyServiceTest {

    @Test
    void applyBacksUpThenUpdatesEveryImageFieldAndReturnsCounts() {
        RustFsMigrationBackupService backupService = mock(RustFsMigrationBackupService.class);
        RustFsMigrationUpdatePlanService updatePlanService = mock(RustFsMigrationUpdatePlanService.class);
        RustFsMigrationMapper mapper = mock(RustFsMigrationMapper.class);
        RustFsMigrationUpdateMappingVo mapping = new RustFsMigrationUpdateMappingVo(
                "/uploads/dish/20260615/noodle.png",
                List.of("/uploads/dish/20260615/noodle.png", "http://localhost:8080/uploads/dish/20260615/noodle.png"),
                "/api/v1/dev/rustfs/preview/dish/20260615/noodle.png",
                "dish/20260615/noodle.png",
                2,
                List.of("dish.cover_image_url", "dish_image.image_url")
        );
        when(backupService.backup()).thenReturn(new RustFsMigrationBackupVo(
                "image_url_migration_backup",
                12,
                29,
                "backup"
        ));
        when(updatePlanService.plan()).thenReturn(new RustFsMigrationUpdatePlanVo(
                "image_url_migration_backup",
                1,
                2,
                List.of("dish.cover_image_url", "dish_image.image_url"),
                List.of(mapping)
        ));
        when(mapper.updateDishCoverImageUrls(List.of(mapping))).thenReturn(1);
        when(mapper.updateDishImageUrls(List.of(mapping))).thenReturn(2);
        when(mapper.updateStudentPostCoverImageUrls(List.of(mapping))).thenReturn(0);
        when(mapper.updateStudentPostImageUrls(List.of(mapping))).thenReturn(0);
        when(mapper.updateReviewImageUrls(List.of(mapping))).thenReturn(0);
        when(mapper.updateSysUserAvatarUrls(List.of(mapping))).thenReturn(0);
        when(mapper.updateMerchantLogoUrls(List.of(mapping))).thenReturn(0);
        when(mapper.updateLotteryPoolCoverImageUrls(List.of(mapping))).thenReturn(1);
        RustFsMigrationApplyService service = new RustFsMigrationApplyService(
                backupService,
                updatePlanService,
                mapper
        );

        RustFsMigrationApplyVo result = service.apply();

        assertThat(result.getBackup().getTotalBackupRows()).isEqualTo(29);
        assertThat(result.getMappingCount()).isEqualTo(1);
        assertThat(result.getTotalUpdatedRows()).isEqualTo(4);
        assertThat(result.getTableUpdates()).containsExactly(
                new RustFsMigrationTableUpdateVo("dish", "cover_image_url", 1),
                new RustFsMigrationTableUpdateVo("dish_image", "image_url", 2),
                new RustFsMigrationTableUpdateVo("student_post", "cover_image_url", 0),
                new RustFsMigrationTableUpdateVo("student_post_image", "image_url", 0),
                new RustFsMigrationTableUpdateVo("review_image", "image_url", 0),
                new RustFsMigrationTableUpdateVo("sys_user", "avatar_url", 0),
                new RustFsMigrationTableUpdateVo("merchant", "logo_url", 0),
                new RustFsMigrationTableUpdateVo("lottery_pool", "cover_image_url", 1)
        );
        inOrder(backupService, updatePlanService, mapper).verify(backupService).backup();
    }
}

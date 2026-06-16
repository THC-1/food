package com.eatnow.backend.file.rustfsdev;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class RustFsMigrationRollbackServiceTest {

    @Test
    void rollbackRestoresEveryImageFieldFromBackupRowsAndReturnsCounts() {
        RustFsMigrationMapper mapper = mock(RustFsMigrationMapper.class);
        when(mapper.countImageUrlBackupRows()).thenReturn(29);
        when(mapper.rollbackDishCoverImageUrls()).thenReturn(1);
        when(mapper.rollbackDishImageUrls()).thenReturn(2);
        when(mapper.rollbackStudentPostCoverImageUrls()).thenReturn(0);
        when(mapper.rollbackStudentPostImageUrls()).thenReturn(3);
        when(mapper.rollbackReviewImageUrls()).thenReturn(4);
        when(mapper.rollbackSysUserAvatarUrls()).thenReturn(5);
        when(mapper.rollbackMerchantLogoUrls()).thenReturn(6);
        when(mapper.rollbackLotteryPoolCoverImageUrls()).thenReturn(7);
        RustFsMigrationRollbackService service = new RustFsMigrationRollbackService(mapper);

        RustFsMigrationRollbackVo result = service.rollback();

        assertThat(result.getBackupTableName()).isEqualTo("image_url_migration_backup");
        assertThat(result.getBackupRows()).isEqualTo(29);
        assertThat(result.getTotalRolledBackRows()).isEqualTo(28);
        assertThat(result.getTableUpdates()).containsExactly(
                new RustFsMigrationTableUpdateVo("dish", "cover_image_url", 1),
                new RustFsMigrationTableUpdateVo("dish_image", "image_url", 2),
                new RustFsMigrationTableUpdateVo("student_post", "cover_image_url", 0),
                new RustFsMigrationTableUpdateVo("student_post_image", "image_url", 3),
                new RustFsMigrationTableUpdateVo("review_image", "image_url", 4),
                new RustFsMigrationTableUpdateVo("sys_user", "avatar_url", 5),
                new RustFsMigrationTableUpdateVo("merchant", "logo_url", 6),
                new RustFsMigrationTableUpdateVo("lottery_pool", "cover_image_url", 7)
        );
        inOrder(mapper).verify(mapper).countImageUrlBackupRows();
    }
}

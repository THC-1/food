package com.eatnow.backend.file.rustfsdev;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class RustFsPreviewPathPromotionServiceTest {

    @Test
    void promoteRewritesEveryImageFieldFromDevPreviewPathToAssetPreviewPath() {
        RustFsMigrationMapper mapper = mock(RustFsMigrationMapper.class);
        when(mapper.promoteDishCoverImagePreviewPath()).thenReturn(1);
        when(mapper.promoteDishImagePreviewPath()).thenReturn(2);
        when(mapper.promoteStudentPostCoverImagePreviewPath()).thenReturn(3);
        when(mapper.promoteStudentPostImagePreviewPath()).thenReturn(4);
        when(mapper.promoteReviewImagePreviewPath()).thenReturn(5);
        when(mapper.promoteSysUserAvatarPreviewPath()).thenReturn(6);
        when(mapper.promoteMerchantLogoPreviewPath()).thenReturn(0);
        when(mapper.promoteLotteryPoolCoverImagePreviewPath()).thenReturn(7);
        RustFsPreviewPathPromotionService service = new RustFsPreviewPathPromotionService(mapper);

        RustFsPreviewPathPromotionVo result = service.promote();

        assertThat(result.getOldPreviewBasePath()).isEqualTo("/api/v1/dev/rustfs/preview");
        assertThat(result.getNewPreviewBasePath()).isEqualTo("/api/v1/assets/preview");
        assertThat(result.getTotalUpdatedRows()).isEqualTo(28);
        assertThat(result.getTableUpdates()).containsExactly(
                new RustFsMigrationTableUpdateVo("dish", "cover_image_url", 1),
                new RustFsMigrationTableUpdateVo("dish_image", "image_url", 2),
                new RustFsMigrationTableUpdateVo("student_post", "cover_image_url", 3),
                new RustFsMigrationTableUpdateVo("student_post_image", "image_url", 4),
                new RustFsMigrationTableUpdateVo("review_image", "image_url", 5),
                new RustFsMigrationTableUpdateVo("sys_user", "avatar_url", 6),
                new RustFsMigrationTableUpdateVo("merchant", "logo_url", 0),
                new RustFsMigrationTableUpdateVo("lottery_pool", "cover_image_url", 7)
        );
    }
}

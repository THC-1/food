package com.eatnow.backend.file.rustfsdev;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;

@Service
@RequiredArgsConstructor
public class RustFsPreviewPathPromotionService {

    public static final String OLD_PREVIEW_BASE_PATH = "/api/v1/dev/rustfs/preview";
    public static final String NEW_PREVIEW_BASE_PATH = "/api/v1/assets/preview";

    private final RustFsMigrationMapper migrationMapper;

    @Transactional
    public RustFsPreviewPathPromotionVo promote() {
        List<RustFsMigrationTableUpdateVo> tableUpdates = new ArrayList<>();
        tableUpdates.add(new RustFsMigrationTableUpdateVo("dish", "cover_image_url",
                migrationMapper.promoteDishCoverImagePreviewPath()));
        tableUpdates.add(new RustFsMigrationTableUpdateVo("dish_image", "image_url",
                migrationMapper.promoteDishImagePreviewPath()));
        tableUpdates.add(new RustFsMigrationTableUpdateVo("student_post", "cover_image_url",
                migrationMapper.promoteStudentPostCoverImagePreviewPath()));
        tableUpdates.add(new RustFsMigrationTableUpdateVo("student_post_image", "image_url",
                migrationMapper.promoteStudentPostImagePreviewPath()));
        tableUpdates.add(new RustFsMigrationTableUpdateVo("review_image", "image_url",
                migrationMapper.promoteReviewImagePreviewPath()));
        tableUpdates.add(new RustFsMigrationTableUpdateVo("sys_user", "avatar_url",
                migrationMapper.promoteSysUserAvatarPreviewPath()));
        tableUpdates.add(new RustFsMigrationTableUpdateVo("merchant", "logo_url",
                migrationMapper.promoteMerchantLogoPreviewPath()));
        tableUpdates.add(new RustFsMigrationTableUpdateVo("lottery_pool", "cover_image_url",
                migrationMapper.promoteLotteryPoolCoverImagePreviewPath()));

        int totalUpdatedRows = tableUpdates.stream()
                .mapToInt(RustFsMigrationTableUpdateVo::updatedRows)
                .sum();
        return new RustFsPreviewPathPromotionVo(
                OLD_PREVIEW_BASE_PATH,
                NEW_PREVIEW_BASE_PATH,
                totalUpdatedRows,
                tableUpdates
        );
    }
}

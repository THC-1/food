package com.eatnow.backend.file.rustfsdev;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;

@Service
@RequiredArgsConstructor
public class RustFsMigrationRollbackService {

    private final RustFsMigrationMapper migrationMapper;

    @Transactional
    public RustFsMigrationRollbackVo rollback() {
        int backupRows = migrationMapper.countImageUrlBackupRows();
        List<RustFsMigrationTableUpdateVo> tableUpdates = new ArrayList<>();
        tableUpdates.add(new RustFsMigrationTableUpdateVo("dish", "cover_image_url",
                migrationMapper.rollbackDishCoverImageUrls()));
        tableUpdates.add(new RustFsMigrationTableUpdateVo("dish_image", "image_url",
                migrationMapper.rollbackDishImageUrls()));
        tableUpdates.add(new RustFsMigrationTableUpdateVo("student_post", "cover_image_url",
                migrationMapper.rollbackStudentPostCoverImageUrls()));
        tableUpdates.add(new RustFsMigrationTableUpdateVo("student_post_image", "image_url",
                migrationMapper.rollbackStudentPostImageUrls()));
        tableUpdates.add(new RustFsMigrationTableUpdateVo("review_image", "image_url",
                migrationMapper.rollbackReviewImageUrls()));
        tableUpdates.add(new RustFsMigrationTableUpdateVo("sys_user", "avatar_url",
                migrationMapper.rollbackSysUserAvatarUrls()));
        tableUpdates.add(new RustFsMigrationTableUpdateVo("merchant", "logo_url",
                migrationMapper.rollbackMerchantLogoUrls()));
        tableUpdates.add(new RustFsMigrationTableUpdateVo("lottery_pool", "cover_image_url",
                migrationMapper.rollbackLotteryPoolCoverImageUrls()));

        int totalRolledBackRows = tableUpdates.stream()
                .mapToInt(RustFsMigrationTableUpdateVo::updatedRows)
                .sum();
        return new RustFsMigrationRollbackVo(
                RustFsMigrationUpdatePlanService.BACKUP_TABLE_NAME,
                backupRows,
                totalRolledBackRows,
                tableUpdates
        );
    }
}

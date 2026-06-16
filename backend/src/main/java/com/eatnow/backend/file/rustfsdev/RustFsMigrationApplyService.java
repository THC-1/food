package com.eatnow.backend.file.rustfsdev;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;

@Service
@RequiredArgsConstructor
public class RustFsMigrationApplyService {

    private final RustFsMigrationBackupService backupService;
    private final RustFsMigrationUpdatePlanService updatePlanService;
    private final RustFsMigrationMapper migrationMapper;

    @Transactional
    public RustFsMigrationApplyVo apply() {
        RustFsMigrationBackupVo backup = backupService.backup();
        RustFsMigrationUpdatePlanVo plan = updatePlanService.plan();
        List<RustFsMigrationUpdateMappingVo> mappings = plan.getMappings();
        List<RustFsMigrationTableUpdateVo> tableUpdates = new ArrayList<>();
        tableUpdates.add(new RustFsMigrationTableUpdateVo("dish", "cover_image_url",
                migrationMapper.updateDishCoverImageUrls(mappings)));
        tableUpdates.add(new RustFsMigrationTableUpdateVo("dish_image", "image_url",
                migrationMapper.updateDishImageUrls(mappings)));
        tableUpdates.add(new RustFsMigrationTableUpdateVo("student_post", "cover_image_url",
                migrationMapper.updateStudentPostCoverImageUrls(mappings)));
        tableUpdates.add(new RustFsMigrationTableUpdateVo("student_post_image", "image_url",
                migrationMapper.updateStudentPostImageUrls(mappings)));
        tableUpdates.add(new RustFsMigrationTableUpdateVo("review_image", "image_url",
                migrationMapper.updateReviewImageUrls(mappings)));
        tableUpdates.add(new RustFsMigrationTableUpdateVo("sys_user", "avatar_url",
                migrationMapper.updateSysUserAvatarUrls(mappings)));
        tableUpdates.add(new RustFsMigrationTableUpdateVo("merchant", "logo_url",
                migrationMapper.updateMerchantLogoUrls(mappings)));
        tableUpdates.add(new RustFsMigrationTableUpdateVo("lottery_pool", "cover_image_url",
                migrationMapper.updateLotteryPoolCoverImageUrls(mappings)));

        int totalUpdatedRows = tableUpdates.stream()
                .mapToInt(RustFsMigrationTableUpdateVo::updatedRows)
                .sum();
        return new RustFsMigrationApplyVo(backup, mappings.size(), totalUpdatedRows, tableUpdates);
    }
}

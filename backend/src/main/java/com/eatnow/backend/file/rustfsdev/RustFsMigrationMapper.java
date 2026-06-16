package com.eatnow.backend.file.rustfsdev;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface RustFsMigrationMapper {

    List<RustFsMigrationImageReference> selectImageReferences();

    void createImageUrlBackupTable();

    int insertImageUrlBackupSnapshot();

    int countImageUrlBackupRows();

    int updateDishCoverImageUrls(@Param("mappings") List<RustFsMigrationUpdateMappingVo> mappings);

    int updateDishImageUrls(@Param("mappings") List<RustFsMigrationUpdateMappingVo> mappings);

    int updateStudentPostCoverImageUrls(@Param("mappings") List<RustFsMigrationUpdateMappingVo> mappings);

    int updateStudentPostImageUrls(@Param("mappings") List<RustFsMigrationUpdateMappingVo> mappings);

    int updateReviewImageUrls(@Param("mappings") List<RustFsMigrationUpdateMappingVo> mappings);

    int updateSysUserAvatarUrls(@Param("mappings") List<RustFsMigrationUpdateMappingVo> mappings);

    int updateMerchantLogoUrls(@Param("mappings") List<RustFsMigrationUpdateMappingVo> mappings);

    int updateLotteryPoolCoverImageUrls(@Param("mappings") List<RustFsMigrationUpdateMappingVo> mappings);

    int rollbackDishCoverImageUrls();

    int rollbackDishImageUrls();

    int rollbackStudentPostCoverImageUrls();

    int rollbackStudentPostImageUrls();

    int rollbackReviewImageUrls();

    int rollbackSysUserAvatarUrls();

    int rollbackMerchantLogoUrls();

    int rollbackLotteryPoolCoverImageUrls();

    int promoteDishCoverImagePreviewPath();

    int promoteDishImagePreviewPath();

    int promoteStudentPostCoverImagePreviewPath();

    int promoteStudentPostImagePreviewPath();

    int promoteReviewImagePreviewPath();

    int promoteSysUserAvatarPreviewPath();

    int promoteMerchantLogoPreviewPath();

    int promoteLotteryPoolCoverImagePreviewPath();
}

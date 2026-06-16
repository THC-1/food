package com.eatnow.backend.file.rustfsdev;

import lombok.AllArgsConstructor;
import lombok.Data;

import java.util.List;

@Data
@AllArgsConstructor
public class RustFsPreviewPathPromotionVo {

    private String oldPreviewBasePath;
    private String newPreviewBasePath;
    private int totalUpdatedRows;
    private List<RustFsMigrationTableUpdateVo> tableUpdates;
}

package com.eatnow.backend.file.rustfsdev;

import lombok.AllArgsConstructor;
import lombok.Data;

import java.util.List;

@Data
@AllArgsConstructor
public class RustFsMigrationApplyVo {

    private RustFsMigrationBackupVo backup;
    private int mappingCount;
    private int totalUpdatedRows;
    private List<RustFsMigrationTableUpdateVo> tableUpdates;
}

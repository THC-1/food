package com.eatnow.backend.file.rustfsdev;

import lombok.AllArgsConstructor;
import lombok.Data;

import java.util.List;

@Data
@AllArgsConstructor
public class RustFsMigrationRollbackVo {

    private String backupTableName;
    private int backupRows;
    private int totalRolledBackRows;
    private List<RustFsMigrationTableUpdateVo> tableUpdates;
}

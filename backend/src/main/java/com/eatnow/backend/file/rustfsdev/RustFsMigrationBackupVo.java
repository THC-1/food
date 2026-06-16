package com.eatnow.backend.file.rustfsdev;

import lombok.AllArgsConstructor;
import lombok.Data;

@Data
@AllArgsConstructor
public class RustFsMigrationBackupVo {

    private String backupTableName;
    private int insertedRows;
    private int totalBackupRows;
    private String message;
}

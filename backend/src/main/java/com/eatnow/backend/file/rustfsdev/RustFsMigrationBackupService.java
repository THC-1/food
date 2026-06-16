package com.eatnow.backend.file.rustfsdev;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class RustFsMigrationBackupService {

    private final RustFsMigrationMapper migrationMapper;

    @Transactional
    public RustFsMigrationBackupVo backup() {
        migrationMapper.createImageUrlBackupTable();
        int insertedRows = migrationMapper.insertImageUrlBackupSnapshot();
        int totalRows = migrationMapper.countImageUrlBackupRows();
        return new RustFsMigrationBackupVo(
                RustFsMigrationUpdatePlanService.BACKUP_TABLE_NAME,
                insertedRows,
                totalRows,
                "Backup table created if absent; original image URLs inserted without overwriting existing backups."
        );
    }
}

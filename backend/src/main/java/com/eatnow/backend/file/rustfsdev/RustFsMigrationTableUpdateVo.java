package com.eatnow.backend.file.rustfsdev;

public record RustFsMigrationTableUpdateVo(
        String tableName,
        String columnName,
        int updatedRows
) {
}

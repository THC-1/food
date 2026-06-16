package com.eatnow.backend.file.rustfsdev;

import lombok.AllArgsConstructor;
import lombok.Data;

import java.util.List;

@Data
@AllArgsConstructor
public class RustFsMigrationUpdatePlanVo {

    private String backupTableName;
    private int mappingCount;
    private int totalReferenceCount;
    private List<String> scannedFields;
    private List<RustFsMigrationUpdateMappingVo> mappings;
}

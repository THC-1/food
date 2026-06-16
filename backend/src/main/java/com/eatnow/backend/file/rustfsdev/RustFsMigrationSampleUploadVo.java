package com.eatnow.backend.file.rustfsdev;

import lombok.AllArgsConstructor;
import lombok.Data;

import java.util.List;

@Data
@AllArgsConstructor
public class RustFsMigrationSampleUploadVo {

    private int requestedLimit;
    private int uploadedCount;
    private int failedCount;
    private int skippedCount;
    private List<RustFsMigrationUploadedItemVo> results;
}

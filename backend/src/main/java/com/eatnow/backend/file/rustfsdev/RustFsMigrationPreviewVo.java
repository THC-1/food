package com.eatnow.backend.file.rustfsdev;

import lombok.AllArgsConstructor;
import lombok.Data;

import java.util.List;

@Data
@AllArgsConstructor
public class RustFsMigrationPreviewVo {

    private int totalReferences;
    private int distinctUrlCount;
    private int localPhysicalFileCount;
    private int existingLocalFileCount;
    private int missingLocalFileCount;
    private int externalUrlCount;
    private int rustfsUrlCount;
    private int otherUrlCount;
    private List<RustFsMigrationCandidateVo> candidates;
    private List<String> missingLocalUrls;
    private List<String> externalUrls;
    private List<String> rustfsUrls;
    private List<String> otherUrls;
}

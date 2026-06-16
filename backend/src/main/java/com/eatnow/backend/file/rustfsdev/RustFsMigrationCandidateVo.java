package com.eatnow.backend.file.rustfsdev;

import lombok.AllArgsConstructor;
import lombok.Data;

import java.util.List;

@Data
@AllArgsConstructor
public class RustFsMigrationCandidateVo {

    private String normalizedUrl;
    private String objectKey;
    private String localPath;
    private long size;
    private int referenceCount;
    private List<String> sourceFields;
}

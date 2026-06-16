package com.eatnow.backend.file.rustfsdev;

import lombok.AllArgsConstructor;
import lombok.Data;

import java.util.List;

@Data
@AllArgsConstructor
public class RustFsMigrationUpdateMappingVo {

    private String normalizedOldUrl;
    private List<String> oldUrlVariants;
    private String newUrl;
    private String objectKey;
    private int referenceCount;
    private List<String> sourceFields;
}

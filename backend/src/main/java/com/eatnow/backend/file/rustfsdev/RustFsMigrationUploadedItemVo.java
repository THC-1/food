package com.eatnow.backend.file.rustfsdev;

import lombok.AllArgsConstructor;
import lombok.Data;

@Data
@AllArgsConstructor
public class RustFsMigrationUploadedItemVo {

    private String oldUrl;
    private String objectKey;
    private String previewUrl;
    private String contentType;
    private long size;
    private String status;
    private String errorMessage;
}

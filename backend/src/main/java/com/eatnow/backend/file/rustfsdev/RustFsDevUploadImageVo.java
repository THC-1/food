package com.eatnow.backend.file.rustfsdev;

import lombok.AllArgsConstructor;
import lombok.Data;

@Data
@AllArgsConstructor
public class RustFsDevUploadImageVo {

    private String bucket;
    private String objectKey;
    private String previewUrl;
    private String contentType;
    private long size;
}

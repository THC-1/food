package com.eatnow.backend.file.rustfsdev;

import java.io.InputStream;

public record RustFsDevImageObject(
        String objectKey,
        String contentType,
        long size,
        InputStream inputStream
) {
}

package com.eatnow.backend.file.rustfsdev;

import java.io.InputStream;

public interface RustFsDevStorageClient {

    void putObject(String bucket, String objectKey, InputStream inputStream, long size, String contentType);

    RustFsDevImageObject getObject(String bucket, String objectKey);
}

package com.eatnow.backend.file.service;

import com.eatnow.backend.common.exception.BusinessException;
import com.eatnow.backend.config.StorageProperties;
import io.minio.BucketExistsArgs;
import io.minio.MakeBucketArgs;
import io.minio.MinioClient;
import io.minio.PutObjectArgs;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import java.io.InputStream;

@Service
@ConditionalOnProperty(prefix = "eatnow.storage", name = "type", havingValue = "rustfs")
public class RustFsFileStorageService extends AbstractFileUploadService {

    private final StorageProperties properties;
    private final MinioClient minioClient;

    public RustFsFileStorageService(StorageProperties properties) {
        if (!properties.isRustfs()) {
            throw new IllegalStateException("RustFS storage requires eatnow.storage.type=rustfs");
        }
        validateRustfsProperties(properties.getRustfs());
        this.properties = properties;
        this.minioClient = MinioClient.builder()
                .endpoint(properties.getRustfs().getEndpoint())
                .credentials(properties.getRustfs().getAccessKey(), properties.getRustfs().getSecretKey())
                .build();
    }

    @Override
    protected void store(MultipartFile file, String objectKey) {
        try {
            ensureBucket();
            try (InputStream inputStream = file.getInputStream()) {
                minioClient.putObject(
                        PutObjectArgs.builder()
                                .bucket(properties.getRustfs().getBucket())
                                .object(objectKey)
                                .stream(inputStream, file.getSize(), -1)
                                .contentType(file.getContentType())
                                .build()
                );
            }
        } catch (Exception exception) {
            throw new BusinessException(HttpStatus.INTERNAL_SERVER_ERROR, "Failed to upload image", exception);
        }
    }

    @Override
    protected String publicUrl(String objectKey) {
        if (StringUtils.hasText(properties.getPublicBaseUrl())) {
            return joinUrl(properties.getPublicBaseUrl(), objectKey);
        }
        return joinUrl(properties.getRustfs().getEndpoint(), properties.getRustfs().getBucket() + "/" + objectKey);
    }

    private void ensureBucket() throws Exception {
        if (!properties.getRustfs().isCreateBucket()) {
            return;
        }
        boolean exists = minioClient.bucketExists(
                BucketExistsArgs.builder()
                        .bucket(properties.getRustfs().getBucket())
                        .build()
        );
        if (!exists) {
            minioClient.makeBucket(
                    MakeBucketArgs.builder()
                            .bucket(properties.getRustfs().getBucket())
                            .build()
            );
        }
    }

    private void validateRustfsProperties(StorageProperties.Rustfs rustfs) {
        if (!StringUtils.hasText(rustfs.getEndpoint())) {
            throw new IllegalStateException("RustFS endpoint must be configured");
        }
        if (!StringUtils.hasText(rustfs.getAccessKey())) {
            throw new IllegalStateException("RustFS access key must be configured");
        }
        if (!StringUtils.hasText(rustfs.getSecretKey())) {
            throw new IllegalStateException("RustFS secret key must be configured");
        }
        if (!StringUtils.hasText(rustfs.getBucket())) {
            throw new IllegalStateException("RustFS bucket must be configured");
        }
    }
}

package com.eatnow.backend.file.rustfsdev;

import com.eatnow.backend.common.exception.BusinessException;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockMultipartFile;

import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.util.Objects;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class RustFsDevImageServiceTest {

    @Test
    void uploadImageStoresImageInConfiguredBucketAndReturnsPreviewUrl() {
        RustFsDevProperties properties = defaultProperties();
        FakeRustFsDevStorageClient storageClient = new FakeRustFsDevStorageClient();
        RustFsDevImageService service = new RustFsDevImageService(properties, storageClient);
        MockMultipartFile file = new MockMultipartFile(
                "file",
                "dish.png",
                "image/png",
                "image-bytes".getBytes()
        );

        RustFsDevUploadImageVo result = service.uploadImage(file, "dish");

        assertThat(storageClient.bucket).isEqualTo("chidian-assets");
        assertThat(storageClient.objectKey).startsWith("dish/");
        assertThat(storageClient.objectKey).endsWith(".png");
        assertThat(storageClient.contentType).isEqualTo("image/png");
        assertThat(storageClient.bytes).isEqualTo("image-bytes".getBytes());
        assertThat(result.getBucket()).isEqualTo("chidian-assets");
        assertThat(result.getObjectKey()).isEqualTo(storageClient.objectKey);
        assertThat(result.getPreviewUrl()).isEqualTo("/api/v1/assets/preview/" + storageClient.objectKey);
        assertThat(result.getSize()).isEqualTo(11);
    }

    @Test
    void uploadImageRejectsNonImageFiles() {
        RustFsDevImageService service = new RustFsDevImageService(defaultProperties(), new FakeRustFsDevStorageClient());
        MockMultipartFile file = new MockMultipartFile(
                "file",
                "notes.txt",
                "text/plain",
                "not image".getBytes()
        );

        assertThatThrownBy(() -> service.uploadImage(file, "dish"))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("image");
    }

    @Test
    void previewRejectsUnsafeObjectKeys() {
        RustFsDevImageService service = new RustFsDevImageService(defaultProperties(), new FakeRustFsDevStorageClient());

        assertThatThrownBy(() -> service.preview("../secret.png"))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("object key");
    }

    private RustFsDevProperties defaultProperties() {
        RustFsDevProperties properties = new RustFsDevProperties();
        properties.setEndpoint("http://localhost:9000");
        properties.setAccessKey("rustfsadmin");
        properties.setSecretKey("rustfsadmin");
        properties.setBucket("chidian-assets");
        return properties;
    }

    private static class FakeRustFsDevStorageClient implements RustFsDevStorageClient {

        private String bucket;
        private String objectKey;
        private String contentType;
        private byte[] bytes;

        @Override
        public void putObject(String bucket, String objectKey, InputStream inputStream, long size, String contentType) {
            this.bucket = bucket;
            this.objectKey = objectKey;
            this.contentType = contentType;
            try {
                this.bytes = inputStream.readAllBytes();
            } catch (Exception exception) {
                throw new IllegalStateException(exception);
            }
        }

        @Override
        public RustFsDevImageObject getObject(String bucket, String objectKey) {
            return new RustFsDevImageObject(
                    objectKey,
                    "image/png",
                    Objects.requireNonNullElse(bytes, new byte[0]).length,
                    new ByteArrayInputStream(Objects.requireNonNullElse(bytes, new byte[0]))
            );
        }
    }
}

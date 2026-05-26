package com.eatnow.backend.file.service;

import com.eatnow.backend.common.exception.BusinessException;
import com.eatnow.backend.config.StorageProperties;
import com.eatnow.backend.file.vo.UploadImageVo;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockMultipartFile;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class LocalFileStorageServiceTest {

    @Test
    void uploadImageStoresFileUnderLocalRootAndReturnsUploadsUrl() throws Exception {
        Path uploadRoot = Files.createTempDirectory(Path.of("target"), "local-storage-").toAbsolutePath().normalize();
        LocalFileStorageService service = new LocalFileStorageService(storageProperties(uploadRoot));
        MockMultipartFile file = new MockMultipartFile(
                "file",
                "dish.jpg",
                "image/jpeg",
                "image-bytes".getBytes()
        );

        UploadImageVo result = service.uploadImage(file, "dish");

        assertThat(result.getUrl()).startsWith("/uploads/dish/");
        Path storedFile = uploadRoot.resolve(result.getUrl().replaceFirst("^/uploads/", "")).normalize();
        assertThat(storedFile.startsWith(uploadRoot)).isTrue();
        assertThat(Files.readString(storedFile)).isEqualTo("image-bytes");
    }

    @Test
    void uploadImageRejectsUnsupportedStorageType() throws Exception {
        StorageProperties properties = storageProperties(Files.createTempDirectory(Path.of("target"), "local-storage-"));
        properties.setType("rustfs");

        assertThatThrownBy(() -> new LocalFileStorageService(properties))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("local");
    }

    @Test
    void uploadImageRejectsNonImageFiles() throws Exception {
        LocalFileStorageService service = new LocalFileStorageService(storageProperties(
                Files.createTempDirectory(Path.of("target"), "local-storage-")
        ));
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

    private StorageProperties storageProperties(Path uploadRoot) {
        StorageProperties properties = new StorageProperties();
        properties.setType("local");
        properties.getLocal().setRoot(uploadRoot.toAbsolutePath().normalize());
        return properties;
    }
}

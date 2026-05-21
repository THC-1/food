package com.eatnow.backend.file.service;

import com.eatnow.backend.config.StorageProperties;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class RustFsFileStorageServiceTest {

    @Test
    void publicUrlUsesConfiguredPublicBaseUrl() {
        StorageProperties properties = rustfsProperties();
        properties.setPublicBaseUrl("https://assets.example.com/eatnow");
        RustFsFileStorageService service = new RustFsFileStorageService(properties);

        assertThat(service.publicUrl("dish/20260516/example.jpg"))
                .isEqualTo("https://assets.example.com/eatnow/dish/20260516/example.jpg");
    }

    @Test
    void publicUrlFallsBackToEndpointBucketUrl() {
        RustFsFileStorageService service = new RustFsFileStorageService(rustfsProperties());

        assertThat(service.publicUrl("avatar/20260516/example.jpg"))
                .isEqualTo("http://localhost:9000/eatnow/avatar/20260516/example.jpg");
    }

    @Test
    void constructorRejectsMissingRustfsEndpoint() {
        StorageProperties properties = rustfsProperties();
        properties.getRustfs().setEndpoint("");

        assertThatThrownBy(() -> new RustFsFileStorageService(properties))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("endpoint");
    }

    private StorageProperties rustfsProperties() {
        StorageProperties properties = new StorageProperties();
        properties.setType("rustfs");
        properties.getRustfs().setEndpoint("http://localhost:9000");
        properties.getRustfs().setAccessKey("access-key");
        properties.getRustfs().setSecretKey("secret-key");
        properties.getRustfs().setBucket("eatnow");
        return properties;
    }
}

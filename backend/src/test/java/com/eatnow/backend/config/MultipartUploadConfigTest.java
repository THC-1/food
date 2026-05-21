package com.eatnow.backend.config;

import jakarta.servlet.MultipartConfigElement;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class MultipartUploadConfigTest {

    @Test
    void multipartConfigAllowsImagesUpToTenMegabytes() {
        MultipartConfigElement configElement = new MultipartUploadConfig().multipartConfigElement();

        assertThat(configElement.getMaxFileSize()).isEqualTo(10 * 1024 * 1024);
        assertThat(configElement.getMaxRequestSize()).isEqualTo(10 * 1024 * 1024);
    }
}

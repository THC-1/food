package com.eatnow.backend.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;

import java.nio.file.Path;
import java.util.Locale;

@Data
@ConfigurationProperties(prefix = "eatnow.storage")
public class StorageProperties {

    private String type = "local";
    private String publicBaseUrl;
    private Local local = new Local();
    private Rustfs rustfs = new Rustfs();

    public boolean isLocal() {
        return "local".equals(normalizedType());
    }

    public boolean isRustfs() {
        return "rustfs".equals(normalizedType());
    }

    private String normalizedType() {
        return type == null ? "local" : type.trim().toLowerCase(Locale.ROOT);
    }

    @Data
    public static class Local {

        private Path root = Path.of("uploads");
    }

    @Data
    public static class Rustfs {

        private String endpoint;
        private String accessKey;
        private String secretKey;
        private String bucket = "eatnow";
        private boolean createBucket = true;
    }
}

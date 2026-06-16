package com.eatnow.backend.file.rustfsdev;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;

@Data
@ConfigurationProperties(prefix = "eatnow.dev-rustfs")
public class RustFsDevProperties {

    private String endpoint = "http://localhost:9000";
    private String accessKey = "rustfsadmin";
    private String secretKey = "rustfsadmin";
    private String bucket = "chidian-assets";
    private boolean createBucket = true;
    private String previewBasePath = "/api/v1/assets/preview";
}

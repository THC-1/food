package com.eatnow.backend.config;

import jakarta.validation.constraints.Min;
import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

@Data
@Validated
@ConfigurationProperties(prefix = "eatnow.embedding")
public class EmbeddingProperties {

    private String provider = "aliyun";
    private String baseUrl = "https://dashscope.aliyuncs.com/compatible-mode/v1";
    private String apiKey;
    private String model = "text-embedding-v4";

    @Min(1)
    private int vectorSize = 1024;

    @Min(1)
    private int timeoutSeconds = 20;
}

package com.eatnow.backend.config;

import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

import java.math.BigDecimal;

@Data
@Validated
@ConfigurationProperties(prefix = "eatnow.vector")
public class VectorProperties {

    private boolean enabled = false;
    private boolean devEndpointsEnabled = false;
    private boolean fallbackToSqlOnFailure = true;

    @Min(1)
    private int searchTopK = 50;

    @DecimalMin("0.0")
    private BigDecimal minScore = new BigDecimal("0.35");

    @Min(1)
    private int filteredCandidateLimit = 500;

    @Min(1)
    private int indexingBatchSize = 16;

    @Valid
    private Qdrant qdrant = new Qdrant();

    @Data
    public static class Qdrant {

        private String url = "http://localhost:6333";
        private String apiKey;
        private String collectionName = "eatnow_dishes";

        @Min(1)
        private int vectorSize = 1024;

        private String distance = "Cosine";
        private boolean autoCreateCollection = true;

        @Min(1)
        private int timeoutSeconds = 20;
    }
}

package com.eatnow.backend.config;

import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.util.StringUtils;
import org.springframework.web.client.RestClient;

import java.time.Duration;

@Configuration
public class QdrantConfig {

    @Bean
    @Qualifier("qdrantRestClient")
    RestClient qdrantRestClient(RestClient.Builder restClientBuilder, VectorProperties properties) {
        SimpleClientHttpRequestFactory requestFactory = new SimpleClientHttpRequestFactory();
        Duration timeout = Duration.ofSeconds(properties.getQdrant().getTimeoutSeconds());
        requestFactory.setConnectTimeout(timeout);
        requestFactory.setReadTimeout(timeout);

        RestClient.Builder builder = restClientBuilder
                .baseUrl(trimTrailingSlash(properties.getQdrant().getUrl()))
                .requestFactory(requestFactory);
        if (StringUtils.hasText(properties.getQdrant().getApiKey())) {
            builder.defaultHeader("api-key", properties.getQdrant().getApiKey());
        }
        return builder.build();
    }

    private String trimTrailingSlash(String value) {
        String trimmed = value.trim();
        while (trimmed.endsWith("/")) {
            trimmed = trimmed.substring(0, trimmed.length() - 1);
        }
        return trimmed;
    }
}

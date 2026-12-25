package com.codedna.backend.submission;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "codedna.judge0")
public record Judge0Properties(
        String baseUrl,
        String apiKey,
        String apiHost,
        int connectTimeoutMs,
        int readTimeoutMs,
        int maxSourceBytes,
        int maxCustomInputBytes,
        int rateLimitPerMinute
) {
    public Judge0Properties {
        if (baseUrl == null || baseUrl.isBlank()) {
            baseUrl = "http://localhost:2358";
        }
        if (connectTimeoutMs <= 0) {
            connectTimeoutMs = 5000;
        }
        if (readTimeoutMs <= 0) {
            readTimeoutMs = 15000;
        }
        if (maxSourceBytes <= 0) {
            maxSourceBytes = 65536;
        }
        if (maxCustomInputBytes <= 0) {
            maxCustomInputBytes = 10240;
        }
        if (rateLimitPerMinute <= 0) {
            rateLimitPerMinute = 15;
        }
    }
}


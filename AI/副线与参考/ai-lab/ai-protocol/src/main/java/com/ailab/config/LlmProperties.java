package com.ailab.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.time.Duration;

@ConfigurationProperties(prefix = "ai.llm")
public record LlmProperties(
        String baseUrl,
        String apiKey,
        String defaultModel,
        Duration connectTimeout,
        Duration readTimeout,
        int maxRetries) {

    public LlmProperties {
        baseUrl = baseUrl == null || baseUrl.isBlank() ? "https://qianfan.baidubce.com/v2" : baseUrl;
        defaultModel = defaultModel == null || defaultModel.isBlank() ? "ernie-4.5-8k-preview" : defaultModel;
        connectTimeout = connectTimeout == null ? Duration.ofSeconds(3) : connectTimeout;
        readTimeout = readTimeout == null ? Duration.ofSeconds(60) : readTimeout;
        maxRetries = maxRetries < 0 ? 0 : maxRetries;
    }
}

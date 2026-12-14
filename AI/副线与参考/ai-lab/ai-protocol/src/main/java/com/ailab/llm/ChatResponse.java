package com.ailab.llm;

public record ChatResponse(
        String model,
        String content,
        TokenUsage usage,
        String finishReason) {
}

package com.ailab.log;

/**
 * 一次模型调用的流水。字段和 llm_call_log 表一一对应。
 * token 相关字段允许为 null，因为流式调用在上游没返回 usage 时拿不到。
 */
public record LlmCallLog(
        String traceId,
        String endpoint,
        String model,
        Integer promptTokens,
        Integer completionTokens,
        Integer totalTokens,
        long latencyMs,
        Long firstTokenMs,
        String status,
        String errorMessage) {
}

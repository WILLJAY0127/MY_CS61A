package com.ailab.llm;

/**
 * 一次模型调用的流水。协议层只定义「要记什么」，
 * 具体写库还是写日志由上层实现 LlmCallObserver 决定。
 * token 字段允许为 null：流式调用在上游没返回 usage 时拿不到。
 */
public record LlmCallRecord(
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

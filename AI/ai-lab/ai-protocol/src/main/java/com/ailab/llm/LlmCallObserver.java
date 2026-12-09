package com.ailab.llm;

/**
 * 模型调用的旁路观察者：协议层发出通知，怎么落地（数据库、日志、指标）由上层决定。
 * 这样 ai-protocol 不依赖 JDBC，也不会反过来依赖业务模块。
 */
public interface LlmCallObserver {

    void onCall(LlmCallRecord record);
}

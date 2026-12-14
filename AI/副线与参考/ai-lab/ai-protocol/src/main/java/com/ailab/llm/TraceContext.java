package com.ailab.llm;

/**
 * traceId 的约定：放在 Reactor Context 与 HTTP Header 里的 key。
 * 定义在协议层，是为了让「谁写 traceId」和「谁读 traceId」不互相依赖。
 */
public final class TraceContext {

    public static final String TRACE_ID = "traceId";
    public static final String HEADER = "X-Trace-Id";

    private TraceContext() {
    }
}

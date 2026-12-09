package com.ailab.llm;

/**
 * 模型调用的统一异常。
 * status 为上游 HTTP 状态码（0 表示本地异常，如未配置 key）；
 * retryable 决定能不能重试：429 限流、5xx 上游抖动、网络超时可重试，
 * 401/403/400 这类配置或参数错误重试多少次都没用。
 */
public class LlmException extends RuntimeException {

    private final int status;
    private final boolean retryable;

    public LlmException(String message) {
        this(message, 0, false, null);
    }

    public LlmException(String message, Throwable cause) {
        this(message, 0, false, cause);
    }

    public LlmException(String message, int status, boolean retryable) {
        this(message, status, retryable, null);
    }

    public LlmException(String message, int status, boolean retryable, Throwable cause) {
        super(message, cause);
        this.status = status;
        this.retryable = retryable;
    }

    public int getStatus() {
        return status;
    }

    public boolean isRetryable() {
        return retryable;
    }
}

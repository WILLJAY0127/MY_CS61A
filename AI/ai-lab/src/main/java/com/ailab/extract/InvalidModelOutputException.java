package com.ailab.extract;

/**
 * 模型输出不符合契约（不是 JSON、缺字段、金额非法、日期格式不对）。
 * 单独一个异常是为了能返回 422，而不是把所有问题都归到 502。
 */
public class InvalidModelOutputException extends RuntimeException {

    public InvalidModelOutputException(String message) {
        super(message);
    }

    public InvalidModelOutputException(String message, Throwable cause) {
        super(message, cause);
    }
}

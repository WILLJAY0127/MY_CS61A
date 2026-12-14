package com.ailab.llm;

import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotEmpty;

import java.util.List;

/**
 * 对外统一入参：屏蔽千帆 / OpenAI / 本地模型在字段名上的差异。
 */
public record ChatRequest(
        @NotEmpty(message = "messages 不能为空")
        List<@Valid ChatMessage> messages,

        String model,

        @DecimalMin(value = "0.0", message = "temperature 不能小于 0")
        @DecimalMax(value = "2.0", message = "temperature 不能大于 2")
        Double temperature,

        @DecimalMin(value = "0.0", message = "topP 不能小于 0")
        @DecimalMax(value = "1.0", message = "topP 不能大于 1")
        Double topP,

        @Min(value = 1, message = "maxTokens 至少为 1")
        @Max(value = 32768, message = "maxTokens 过大")
        Integer maxTokens,

        // 话题重复惩罚：值越大越不愿意重复已出现的话题，一般保持默认 0
        @DecimalMin(value = "-2.0", message = "presencePenalty 不能小于 -2")
        @DecimalMax(value = "2.0", message = "presencePenalty 不能大于 2")
        Double presencePenalty,

        // 词频重复惩罚：值越大越不愿意重复用词，一般保持默认 0
        @DecimalMin(value = "-2.0", message = "frequencyPenalty 不能小于 -2")
        @DecimalMax(value = "2.0", message = "frequencyPenalty 不能大于 2")
        Double frequencyPenalty,

        // 结构化输出：传 {"type":"json_object"} 时模型必须返回一个 JSON 对象
        ResponseFormat responseFormat) {

    public String modelOrDefault(String fallback) {
        return model == null || model.isBlank() ? fallback : model;
    }

    public double temperatureOrDefault() {
        return temperature == null ? 0.7 : temperature;
    }

    public int maxTokensOrDefault() {
        return maxTokens == null ? 1024 : maxTokens;
    }
}

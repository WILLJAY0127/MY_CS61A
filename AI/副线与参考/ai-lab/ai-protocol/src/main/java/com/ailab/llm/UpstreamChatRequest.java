package com.ailab.llm;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.List;

/**
 * 上游（OpenAI 兼容）请求体，字段名随协议走，不对外暴露。
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record UpstreamChatRequest(
        String model,
        List<ChatMessage> messages,
        double temperature,
        @JsonProperty("top_p") Double topP,
        @JsonProperty("max_tokens") int maxTokens,
        @JsonProperty("presence_penalty") Double presencePenalty,
        @JsonProperty("frequency_penalty") Double frequencyPenalty,
        boolean stream,
        @JsonProperty("stream_options") StreamOptions streamOptions,
        @JsonProperty("response_format") ResponseFormat responseFormat) {

    public record StreamOptions(@JsonProperty("include_usage") boolean includeUsage) {
    }
}

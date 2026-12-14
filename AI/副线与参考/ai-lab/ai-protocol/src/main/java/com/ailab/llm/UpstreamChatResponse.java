package com.ailab.llm;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.List;

@JsonIgnoreProperties(ignoreUnknown = true)
public record UpstreamChatResponse(
        String model,
        List<Choice> choices,
        TokenUsage usage) {

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Choice(
            ChatMessage message,
            @JsonProperty("finish_reason") String finishReason) {
    }
}

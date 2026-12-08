package com.ailab.llm;

import com.ailab.config.LlmProperties;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import reactor.util.retry.Retry;

import java.time.Duration;

/**
 * 千帆 v2（OpenAI 兼容协议）实现。
 * 换 OpenAI / DeepSeek / 本地 vLLM 时，只需要改 application.yml 的 base-url 与 api-key。
 */
@Component
public class QianfanLlmClient implements LlmClient {

    private static final Logger log = LoggerFactory.getLogger(QianfanLlmClient.class);
    private static final String DONE = "[DONE]";

    private final WebClient webClient;
    private final LlmProperties properties;
    private final ObjectMapper objectMapper;

    public QianfanLlmClient(WebClient llmWebClient,
                            LlmProperties properties,
                            ObjectMapper objectMapper) {
        this.webClient = llmWebClient;
        this.properties = properties;
        this.objectMapper = objectMapper;
    }

    @Override
    public Mono<ChatResponse> chat(ChatRequest request) {
        long start = System.currentTimeMillis();
        return webClient.post()
                .uri("/chat/completions")
                .header(HttpHeaders.AUTHORIZATION, bearer())
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(toUpstream(request, false))
                .retrieve()
                .onStatus(HttpStatusCode::isError, response -> response.bodyToMono(String.class)
                        .defaultIfEmpty("")
                        .map(body -> new LlmException(
                                "模型调用失败: HTTP " + response.statusCode().value() + " " + body)))
                .bodyToMono(UpstreamChatResponse.class)
                .timeout(properties.readTimeout())
                // 只对网络异常/超时重试；4xx、5xx 已在上游转成 LlmException，直接透出
                .retryWhen(Retry.backoff(properties.maxRetries(), Duration.ofMillis(500))
                        .filter(this::retryable))
                .map(this::toChatResponse)
                .doOnNext(response -> log.info("chat 完成: model={}, tokens={}, cost={}ms",
                        response.model(),
                        response.usage() == null ? 0 : response.usage().totalTokens(),
                        System.currentTimeMillis() - start))
                .doOnError(error -> log.warn("chat 失败: {}", error.toString()));
    }

    @Override
    public Flux<String> stream(ChatRequest request) {
        long start = System.currentTimeMillis();
        return webClient.post()
                .uri("/chat/completions")
                .header(HttpHeaders.AUTHORIZATION, bearer())
                .contentType(MediaType.APPLICATION_JSON)
                .accept(MediaType.TEXT_EVENT_STREAM)
                .bodyValue(toUpstream(request, true))
                .retrieve()
                .onStatus(HttpStatusCode::isError, response -> response.bodyToMono(String.class)
                        .defaultIfEmpty("")
                        .map(body -> new LlmException(
                                "模型流式调用失败: HTTP " + response.statusCode().value() + " " + body)))
                .bodyToFlux(String.class)
                .takeUntil(DONE::equals)
                // 流已经开始输出后不做重试，否则会重复吐字；重试只放在 chat()
                .concatMap(this::extractDelta)
                .filter(delta -> !delta.isEmpty())
                .timeout(properties.readTimeout())
                .doOnComplete(() -> log.info("stream 完成: cost={}ms", System.currentTimeMillis() - start))
                .doOnError(error -> log.warn("stream 失败: {}", error.toString()));
    }

    /** 解析 SSE 分片中的 choices[0].delta.content；usage 分片没有 content，直接返回空。 */
    private Mono<String> extractDelta(String raw) {
        return Mono.fromCallable(() -> {
            JsonNode root = objectMapper.readTree(raw);
            JsonNode choices = root.path("choices");
            if (!choices.isArray() || choices.isEmpty()) {
                return "";
            }
            String delta = choices.get(0).path("delta").path("content").asText("");
            return delta;
        }).onErrorReturn("");
    }

    private UpstreamChatRequest toUpstream(ChatRequest request, boolean stream) {
        return new UpstreamChatRequest(
                request.modelOrDefault(properties.defaultModel()),
                request.messages(),
                request.temperatureOrDefault(),
                request.topP(),
                request.maxTokensOrDefault(),
                stream,
                stream ? new UpstreamChatRequest.StreamOptions(true) : null);
    }

    private ChatResponse toChatResponse(UpstreamChatResponse upstream) {
        String content = "";
        String finishReason = null;
        if (upstream.choices() != null && !upstream.choices().isEmpty()) {
            UpstreamChatResponse.Choice choice = upstream.choices().get(0);
            content = choice.message() == null ? "" : choice.message().content();
            finishReason = choice.finishReason();
        }
        return new ChatResponse(
                upstream.model() == null ? properties.defaultModel() : upstream.model(),
                content,
                upstream.usage() == null ? TokenUsage.EMPTY : upstream.usage(),
                finishReason);
    }

    private String bearer() {
        if (properties.apiKey() == null || properties.apiKey().isBlank()) {
            throw new LlmException("未配置 ai.llm.api-key（可用环境变量 QIANFAN_API_KEY）");
        }
        return "Bearer " + properties.apiKey();
    }

    private boolean retryable(Throwable error) {
        return !(error instanceof LlmException);
    }
}

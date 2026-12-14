package com.ailab.llm;

import com.ailab.config.LlmProperties;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.ClientResponse;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import reactor.core.publisher.SignalType;
import reactor.util.context.ContextView;
import reactor.util.retry.Retry;

import java.time.Duration;
import java.util.concurrent.atomic.AtomicLong;
import java.util.concurrent.atomic.AtomicReference;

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
    private final LlmCallObserver callObserver;

    public QianfanLlmClient(WebClient llmWebClient,
                            LlmProperties properties,
                            ObjectMapper objectMapper,
                            ObjectProvider<LlmCallObserver> callObservers) {
        this.webClient = llmWebClient;
        this.properties = properties;
        this.objectMapper = objectMapper;
        this.callObserver = callObservers.getIfAvailable();
    }

    @Override
    public Mono<ChatResponse> chat(ChatRequest request) {
        return Mono.deferContextual(context -> {
            String traceId = traceId(context);
            long start = System.currentTimeMillis();

            return webClient.post()
                    .uri("/chat/completions")
                    .header(HttpHeaders.AUTHORIZATION, bearer())
                    .contentType(MediaType.APPLICATION_JSON)
                    .bodyValue(toUpstream(request, false))
                    .retrieve()
                    .onStatus(HttpStatusCode::isError, this::toError)
                    .bodyToMono(UpstreamChatResponse.class)
                    .timeout(properties.readTimeout())
                    // 只重试「值得重试」的：网络异常、超时、429、5xx
                    .retryWhen(Retry.backoff(properties.maxRetries(), Duration.ofMillis(500))
                            .filter(this::retryable))
                    .map(this::toChatResponse)
                    .doOnNext(response -> {
                        TokenUsage usage = response.usage() == null ? TokenUsage.EMPTY : response.usage();
                        long cost = System.currentTimeMillis() - start;
                        record(new LlmCallRecord(traceId, "chat", response.model(),
                                usage.promptTokens(), usage.completionTokens(), usage.totalTokens(),
                                cost, null, "OK", null));
                        log.info("chat 完成: traceId={}, model={}, tokens={}, cost={}ms",
                                traceId, response.model(), usage.totalTokens(), cost);
                    })
                    .doOnError(error -> {
                        long cost = System.currentTimeMillis() - start;
                        record(new LlmCallRecord(traceId, "chat",
                                request.modelOrDefault(properties.defaultModel()),
                                null, null, null, cost, null, "ERROR", brief(error)));
                        log.warn("chat 失败: traceId={}, error={}", traceId, error.toString());
                    });
        });
    }

    @Override
    public Flux<String> stream(ChatRequest request) {
        return Flux.deferContextual(context -> {
            String traceId = traceId(context);
            long start = System.currentTimeMillis();

            // 流式调用的 usage 只在最后一个分片里出现（前提是开启 include_usage）
            AtomicReference<TokenUsage> usageRef = new AtomicReference<>(TokenUsage.EMPTY);
            AtomicLong firstTokenAt = new AtomicLong(0);
            AtomicReference<Throwable> errorRef = new AtomicReference<>();

            return webClient.post()
                    .uri("/chat/completions")
                    .header(HttpHeaders.AUTHORIZATION, bearer())
                    .contentType(MediaType.APPLICATION_JSON)
                    .accept(MediaType.TEXT_EVENT_STREAM)
                    .bodyValue(toUpstream(request, true))
                    .retrieve()
                    .onStatus(HttpStatusCode::isError, this::toError)
                    .bodyToFlux(String.class)
                    .doOnNext(raw -> captureUsage(raw, usageRef))
                    .takeUntil(DONE::equals)
                    // 流只要开始吐字就不能重试，否则用户会看到重复内容
                    .concatMap(this::extractDelta)
                    .filter(delta -> !delta.isEmpty())
                    .doOnNext(delta -> firstTokenAt.compareAndSet(0, System.currentTimeMillis()))
                    .timeout(properties.readTimeout())
                    .doOnError(errorRef::set)
                    // doFinally 能同时覆盖完成、报错、客户端主动断开三种情况
                    .doFinally(signal -> recordStream(traceId, request, start, usageRef, firstTokenAt, errorRef, signal));
        });
    }

    private void recordStream(String traceId,
                              ChatRequest request,
                              long start,
                              AtomicReference<TokenUsage> usageRef,
                              AtomicLong firstTokenAt,
                              AtomicReference<Throwable> errorRef,
                              SignalType signal) {
        TokenUsage usage = usageRef.get();
        Long firstTokenMs = firstTokenAt.get() == 0 ? null : firstTokenAt.get() - start;
        String status = switch (signal) {
            case ON_COMPLETE -> "OK";
            case CANCEL -> "CANCELLED";
            default -> "ERROR";
        };
        long cost = System.currentTimeMillis() - start;

        record(new LlmCallRecord(traceId, "stream",
                request.modelOrDefault(properties.defaultModel()),
                usage.promptTokens(), usage.completionTokens(), usage.totalTokens(),
                cost, firstTokenMs, status, errorRef.get() == null ? null : brief(errorRef.get())));
        log.info("stream 结束: traceId={}, status={}, firstToken={}ms, cost={}ms",
                traceId, status, firstTokenMs, cost);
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

    /** 开启 include_usage 后，最后一个分片会带 usage，这里顺手收集起来用于成本统计。 */
    private void captureUsage(String raw, AtomicReference<TokenUsage> usageRef) {
        if (raw == null || !raw.contains("\"usage\"")) {
            return;
        }
        try {
            JsonNode usage = objectMapper.readTree(raw).path("usage");
            if (usage.isObject()) {
                usageRef.set(objectMapper.treeToValue(usage, TokenUsage.class));
            }
        } catch (Exception ignored) {
            // usage 解析失败不影响正文输出
        }
    }

    private UpstreamChatRequest toUpstream(ChatRequest request, boolean stream) {
        return new UpstreamChatRequest(
                request.modelOrDefault(properties.defaultModel()),
                request.messages(),
                request.temperatureOrDefault(),
                request.topP(),
                request.maxTokensOrDefault(),
                request.presencePenalty(),
                request.frequencyPenalty(),
                stream,
                stream ? new UpstreamChatRequest.StreamOptions(true) : null,
                request.responseFormat());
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

    /** 把上游错误统一成 LlmException，并标记这个状态码值不值得重试。 */
    private Mono<LlmException> toError(ClientResponse response) {
        int status = response.statusCode().value();
        return response.bodyToMono(String.class)
                .defaultIfEmpty("")
                .map(body -> new LlmException(
                        "模型调用失败: HTTP " + status + " " + body,
                        status,
                        isRetryableStatus(status)));
    }

    /** 429 是限流，5xx 是上游抖动，这两种重试有意义；4xx 是请求本身错了，重试没用。 */
    private boolean isRetryableStatus(int status) {
        return status == 429 || status >= 500;
    }

    private boolean retryable(Throwable error) {
        if (error instanceof LlmException llmException) {
            return llmException.isRetryable();
        }
        // 超时、连接重置等网络异常在这里
        return true;
    }

    private String traceId(ContextView context) {
        return context.getOrDefault(TraceContext.TRACE_ID, "-");
    }

    /** 没有注册观察者时（比如单独跑 protocol 的单测）就静默跳过。 */
    private void record(LlmCallRecord record) {
        if (callObserver != null) {
            callObserver.onCall(record);
        }
    }

    private String brief(Throwable error) {
        String message = error.getMessage() == null ? error.toString() : error.getMessage();
        return message.length() <= 500 ? message : message.substring(0, 500) + "...";
    }

    private String bearer() {
        if (properties.apiKey() == null || properties.apiKey().isBlank()) {
            throw new LlmException("未配置 ai.llm.api-key（可用环境变量 QIANFAN_API_KEY）");
        }
        return "Bearer " + properties.apiKey();
    }
}

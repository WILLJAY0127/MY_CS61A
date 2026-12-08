package com.ailab.llm;

import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

/**
 * 大模型统一入口：换平台只换实现，上层不感知。
 */
public interface LlmClient {

    /** 同步（非流式）对话。 */
    Mono<ChatResponse> chat(ChatRequest request);

    /** 流式对话，逐段返回增量文本，结束由调用方 concat 一个 [DONE] 事件。 */
    Flux<String> stream(ChatRequest request);
}

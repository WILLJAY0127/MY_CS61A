package com.ailab.trace;

import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import org.springframework.web.server.WebFilter;
import org.springframework.web.server.WebFilterChain;
import reactor.core.publisher.Mono;

import java.util.UUID;

/**
 * 给每个请求分配 traceId，并写进 Reactor Context。
 * 好处是模型调用、后续 RAG 检索都能复用同一个 traceId，串起整条链路。
 */
@Component
public class TraceIdWebFilter implements WebFilter {

    /** 放在 Reactor Context 与 HTTP Header 里的统一 key。 */
    public static final String TRACE_ID = "traceId";
    public static final String HEADER = "X-Trace-Id";

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, WebFilterChain chain) {
        String traceId = exchange.getRequest().getHeaders().getFirst(HEADER);
        if (traceId == null || traceId.isBlank()) {
            traceId = UUID.randomUUID().toString().replace("-", "").substring(0, 16);
        }
        // 回写给调用方，排查问题时可以直接拿这个 id 去查
        exchange.getResponse().getHeaders().set(HEADER, traceId);

        String finalTraceId = traceId;
        return chain.filter(exchange)
                .contextWrite(context -> context.put(TRACE_ID, finalTraceId));
    }
}

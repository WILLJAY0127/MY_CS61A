package com.ailab.trace;

import com.ailab.llm.TraceContext;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import org.springframework.web.server.WebFilter;
import org.springframework.web.server.WebFilterChain;
import reactor.core.publisher.Mono;

import java.util.UUID;

/**
 * 给每个请求分配 traceId，并写进 Reactor Context。
 * key 的约定放在协议层的 TraceContext，避免「写 traceId 的地方」和「读 traceId 的地方」互相依赖。
 */
@Component
public class TraceIdWebFilter implements WebFilter {

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, WebFilterChain chain) {
        String traceId = exchange.getRequest().getHeaders().getFirst(TraceContext.HEADER);
        if (traceId == null || traceId.isBlank()) {
            traceId = UUID.randomUUID().toString().replace("-", "").substring(0, 16);
        }
        // 回写给调用方，排查问题时可以直接拿这个 id 去查
        exchange.getResponse().getHeaders().set(TraceContext.HEADER, traceId);

        String finalTraceId = traceId;
        return chain.filter(exchange)
                .contextWrite(context -> context.put(TraceContext.TRACE_ID, finalTraceId));
    }
}

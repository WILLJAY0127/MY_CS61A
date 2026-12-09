package com.ailab.log;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Mono;
import reactor.core.scheduler.Schedulers;

/**
 * 把调用流水写进 PostgreSQL。
 * 关键点：响应式链路里不能同步写库，否则会卡住事件循环线程，
 * 所以切到 boundedElastic 上异步执行，并且写失败只记日志、不影响主流程。
 */
@Service
public class LlmCallLogService {

    private static final Logger log = LoggerFactory.getLogger(LlmCallLogService.class);

    private static final String INSERT_SQL = """
            INSERT INTO llm_call_log
                (trace_id, endpoint, model, prompt_tokens, completion_tokens, total_tokens,
                 latency_ms, first_token_ms, status, error_message)
            VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
            """;

    private final JdbcTemplate jdbcTemplate;

    public LlmCallLogService(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    /** 异步落库，调用方不需要关心结果。 */
    public void recordAsync(LlmCallLog entry) {
        Mono.fromRunnable(() -> insert(entry))
                .subscribeOn(Schedulers.boundedElastic())
                .subscribe(ignored -> { }, error -> log.warn("写入调用日志失败: traceId={}, error={}",
                        entry.traceId(), error.toString()));
    }

    private void insert(LlmCallLog entry) {
        jdbcTemplate.update(INSERT_SQL,
                entry.traceId(),
                entry.endpoint(),
                entry.model(),
                entry.promptTokens(),
                entry.completionTokens(),
                entry.totalTokens(),
                entry.latencyMs(),
                entry.firstTokenMs(),
                entry.status(),
                entry.errorMessage());
    }
}

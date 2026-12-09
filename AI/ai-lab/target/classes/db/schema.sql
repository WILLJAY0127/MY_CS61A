-- 向量库初始化脚本：docker compose 首次启动时自动执行
-- embedding 维度按你选的模型改：bge-large-zh / ernie embedding 多为 1024 维

CREATE EXTENSION IF NOT EXISTS vector;

CREATE TABLE IF NOT EXISTS kb_document (
    id           BIGSERIAL PRIMARY KEY,
    title        TEXT        NOT NULL,
    source_uri   TEXT,
    content_hash CHAR(64)    NOT NULL,
    created_at   TIMESTAMPTZ NOT NULL DEFAULT now(),
    -- 幂等：同一份文件重复上传不会产生第二条文档
    CONSTRAINT uk_kb_document_hash UNIQUE (content_hash)
);

CREATE TABLE IF NOT EXISTS kb_chunk (
    id           BIGSERIAL PRIMARY KEY,
    doc_id       BIGINT      NOT NULL REFERENCES kb_document (id) ON DELETE CASCADE,
    chunk_index  INT         NOT NULL,
    content      TEXT        NOT NULL,
    content_hash CHAR(64)    NOT NULL,
    embedding    vector(1024),
    created_at   TIMESTAMPTZ NOT NULL DEFAULT now(),
    -- 幂等：同一文档下相同内容的分块不重复入库
    CONSTRAINT uk_kb_chunk_doc_hash UNIQUE (doc_id, content_hash)
);

-- 余弦距离的 HNSW 索引，数据量小的时候不加也行
CREATE INDEX IF NOT EXISTS idx_kb_chunk_embedding
    ON kb_chunk USING hnsw (embedding vector_cosine_ops);

CREATE INDEX IF NOT EXISTS idx_kb_chunk_doc_id ON kb_chunk (doc_id);

-- ============================================================
-- 第 1 周：模型调用流水。一次请求一行，traceId 用来串起整条链路。
-- 这张表回答三个问题：调了哪个模型、花了多少 token、慢在哪一步。
-- ============================================================
CREATE TABLE IF NOT EXISTS llm_call_log (
    id                 BIGSERIAL PRIMARY KEY,
    trace_id           VARCHAR(64)  NOT NULL,
    endpoint           VARCHAR(32)  NOT NULL,
    model              VARCHAR(128),
    prompt_tokens      INT,
    completion_tokens  INT,
    total_tokens       INT,
    latency_ms         BIGINT       NOT NULL,
    first_token_ms     BIGINT,
    status             VARCHAR(16)  NOT NULL,
    error_message      TEXT,
    created_at         TIMESTAMPTZ  NOT NULL DEFAULT now()
);

CREATE INDEX IF NOT EXISTS idx_llm_call_log_trace_id ON llm_call_log (trace_id);
CREATE INDEX IF NOT EXISTS idx_llm_call_log_created_at ON llm_call_log (created_at DESC);


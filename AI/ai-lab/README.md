# ai-lab

后端 AI 能力练习工程。目标不是做产品，而是把「模型调用、流式、重试、结构化输出、调用观测」这些底座亲手写一遍，后面第 2~8 周都在这上面加模块。

## 技术栈

- Java 17 + Spring Boot 3.2.5（WebFlux / WebClient）
- PostgreSQL 16 + pgvector（向量库，第 3 周启用）
- Redis 7（会话、缓存、限流，第 2/5 周启用）
- Maven

## 快速开始

```powershell
cd d:\myfile\MY_CS61A\AI\ai-lab

# 1. 起依赖（PostgreSQL + Redis）
docker compose up -d

# 2. 配千帆 API Key（控制台「应用接入」创建，bce-v3/ 开头）
$env:QIANFAN_API_KEY="bce-v3/ALTAK-xxxx"

# 3. 启动
mvn spring-boot:run
```

> 应用启动时会自动执行 `src/main/resources/db/schema.sql`（全部是 `IF NOT EXISTS`，幂等）。
> 所以 **必须先起 PostgreSQL**，否则启动会失败。

## 接口

| 方法 | 路径 | 说明 | 对应周 |
| --- | --- | --- | --- |
| POST | `/ai/chat` | 同步对话，返回完整文本 + token 用量 | 第 1 周 |
| POST | `/ai/chat/stream` | SSE 流式对话，逐段返回 delta | 第 1 周 |
| POST | `/ai/extract/invoice` | JSON Mode 抽取发票字段，返回结构化对象 | 第 1 周 |

所有请求都可以带 `X-Trace-Id`，不传则自动生成，响应头会回写同一个值，同时落进 `llm_call_log` 表。

### 同步对话

```powershell
curl.exe -X POST http://localhost:8080/ai/chat `
  -H "Content-Type: application/json" `
  -d '{\"messages\":[{\"role\":\"user\",\"content\":\"一句话解释保单等待期\"}]}'
```

### 流式对话

PowerShell 里引号容易出问题，建议把请求体写进 `body.json`：

```json
{"messages":[{"role":"user","content":"从1数到100"}],"maxTokens":500}
```

```powershell
curl.exe -N -X POST http://localhost:8080/ai/chat/stream `
  -H "Content-Type: application/json" --data-binary "@body.json"
```

`-N` 关闭缓冲，能逐段打印才算流式真的通了。

### 发票抽取

```powershell
curl.exe -X POST http://localhost:8080/ai/extract/invoice `
  -H "Content-Type: application/json" `
  -d '{\"text\":\"北京某某科技有限公司 发票号码 12345678 开票日期 2026-11-20 价税合计 1130.00 税额 130.00 购买方 张三 销售方 北京某某科技有限公司\"}'
```

模型输出不符合契约时返回 `422 INVALID_MODEL_OUTPUT`，而不是 500 或 502。

## 目录结构

```
ai-lab
├── src/main/java/com/ailab
│   ├── llm/        # 协议层：统一 DTO、千帆实现、异常与重试
│   ├── api/        # 对外接口与统一异常处理
│   ├── trace/      # traceId 过滤器
│   ├── log/        # 调用流水落库
│   ├── extract/    # JSON Mode 结构化抽取
│   └── config/     # WebClient、配置绑定
└── src/main/resources
    ├── application.yml
    └── db/schema.sql
```

## 现在 ai-lab 里都是第 1 周的东西吗？

不是。现在大概是 **70% 第 1 周 + 30% 为后面埋的伏笔**：

| 目录 / 内容 | 属于哪周 | 状态 |
| --- | --- | --- |
| `llm/` 协议封装、重试、错误映射 | 第 1 周 | ✅ 已完成 |
| `api/ChatController` 同步 + 流式 | 第 1 周 | ✅ 已完成 |
| `trace/` + `log/` + `llm_call_log` 表 | 第 1 周 | ✅ 已完成 |
| `extract/` JSON Mode 发票抽取 | 第 1 周 | ✅ 已完成 |
| `db/schema.sql` 里的 `kb_document` / `kb_chunk` / `vector(1024)` | 第 3~4 周 | ⏳ 建了表，代码还没接 |
| `docker-compose.yml` 里的 Redis | 第 2 周（会话记忆）/ 第 5 周（限流缓存） | ⏳ 起了容器，还没用 |
| 工作流引擎（Node / WorkflowEngine） | 第 2 周 | ❌ 未开始 |
| RAG 解析、切分、检索、重排 | 第 3~4 周 | ❌ 未开始 |

一句话：**第 1 周已经完整可跑，第 3 周的地基（表结构）顺手埋好了，Redis 先起着但没接线。**

## 常见问题

**Q：`curl` 报 `Invoke-WebRequest` 的参数错误？**
PowerShell 里 `curl` 是 `Invoke-WebRequest` 的别名，必须写 `curl.exe`。

**Q：启动报 `Connection to localhost:5432 refused`？**
没起 PostgreSQL，先 `docker compose up -d`。

**Q：流式接口返回很快但只在最后一次性输出？**
客户端缓冲问题。`curl.exe` 要加 `-N`；Nginx 反代要关 `proxy_buffering`。

**Q：调用记录里没有 token 数？**
流式调用的 usage 在最后一个分片里，已经开启 `stream_options.include_usage`，但部分模型不返回，此时 token 字段为空是正常的。

**Q：想换成 DeepSeek / 本地 vLLM？**
只改 `application.yml` 的 `ai.llm.base-url`、`api-key`、`default-model`，代码不用动。

## 与 8 周计划的关系

完整计划见 [AI 后端能力 8 周提升计划](../AI后端能力8周提升计划.md)，本周逐日任务见 [第 1 周执行手册](第1周执行手册.md)。

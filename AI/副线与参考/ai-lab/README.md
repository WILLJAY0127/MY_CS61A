# ai-lab

后端 AI 能力练习工程。目标不是做产品，而是把「模型调用、流式、重试、结构化输出、调用观测」这些底座亲手写一遍，后面第 2~8 周都在这上面加模块。

工程是**多模块 Maven**，模块边界就是 8 周计划里的能力边界：现在只有 `ai-protocol` 和 `ai-app` 有代码，其余模块先占位，随周填充。

## 技术栈

- Java 17 + Spring Boot 3.2.5（WebFlux / WebClient）
- PostgreSQL 16 + pgvector（向量库，第 3 周启用）
- Redis 7（会话、缓存、限流，第 2/5 周启用）
- Maven（多模块）

## 快速开始

```powershell
cd d:\myfile\MY_CS61A\AI\ai-lab

# 1. 起依赖（PostgreSQL + Redis）
docker compose up -d

# 2. 配千帆 API Key（控制台「应用接入」创建，bce-v3/ 开头）
$env:QIANFAN_API_KEY="bce-v3/ALTAK-xxxx"

# 3. 首次构建：把各模块装进本地仓库（多模块必须这一步）
mvn -DskipTests install

# 4. 启动可执行模块
mvn -pl ai-app spring-boot:run
```

> 应用启动时会自动执行 `ai-app/src/main/resources/db/schema.sql`（全部是 `IF NOT EXISTS`，幂等）。
> 所以 **必须先起 PostgreSQL**，否则启动会失败。
>
> 改了 `ai-protocol` 的代码之后，要重新 `mvn -DskipTests install`，否则 `ai-app` 用的还是本地仓库里的旧 jar。这是多模块唯一比单模块麻烦的地方。

## 模块结构

```
ai-lab                       # 父 POM：只做模块聚合与版本管理
├── ai-protocol              # 第 1 周 ✅ 协议层：LlmClient、DTO、重试、traceId 约定
│   └── com/ailab/{llm, config}
├── ai-workflow              # 第 2 周 ⏳ DAG 编排、变量插值、会话记忆
├── ai-rag                   # 第 3~4 周 ⏳ 解析、切分、embedding、检索、重排
├── ai-gateway               # 第 5、7 周 ⏳ 限流、缓存、多模型路由、成本
├── ai-eval                  # 第 6 周 ⏳ 评估集、指标、回归基线
└── ai-app                   # 第 1 周 ✅ 可执行入口：接口、异常处理、过滤器、落库
    └── com/ailab/{api, extract, trace, log}
```

依赖方向是单向的：

```
ai-app ──> ai-workflow / ai-rag / ai-gateway / ai-eval ──> ai-protocol
```

`ai-protocol` 不依赖任何业务模块，所以换模型、加编排都不会反过来污染协议层。

**为什么调用日志不在 protocol 里**：协议层只定义 `LlmCallObserver` 接口，`ai-app` 用 JDBC 实现它。这样 protocol 不需要依赖 JDBC，将来把日志改成写 Kafka 或打指标，也只换一个实现。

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

## 现在 ai-lab 里都是第 1 周的东西吗？

不是。是「第 1 周已实现 + 其余模块按计划占位」：

| 模块 / 内容 | 属于哪周 | 状态 |
| --- | --- | --- |
| `ai-protocol`：协议封装、重试、错误映射 | 第 1 周 | ✅ 已完成 |
| `ai-app`：同步 + 流式接口 | 第 1 周 | ✅ 已完成 |
| `ai-app/trace` + `ai-app/log` + `llm_call_log` | 第 1 周 | ✅ 已完成 |
| `ai-app/extract` JSON Mode 发票抽取 | 第 1 周 | ✅ 已完成 |
| `schema.sql` 里的 `kb_document` / `kb_chunk` / `vector(1024)` | 第 3~4 周 | ⏳ 建了表，代码没接 |
| `docker-compose.yml` 里的 Redis | 第 2 / 5 周 | ⏳ 起了容器，还没用 |
| `ai-workflow` | 第 2 周 | ⏳ 空模块 |
| `ai-rag` | 第 3~4 周 | ⏳ 空模块 |
| `ai-gateway` | 第 5、7 周 | ⏳ 空模块 |
| `ai-eval` | 第 6 周 | ⏳ 空模块 |

一句话：**第 1 周已经完整可跑，模块骨架按 8 周计划一次性搭好，后面每周只往对应模块里填代码。**

## 常见问题

**Q：`curl` 报 `Invoke-WebRequest` 的参数错误？**
PowerShell 里 `curl` 是 `Invoke-WebRequest` 的别名，必须写 `curl.exe`。

**Q：启动报 `Connection to localhost:5432 refused`？**
没起 PostgreSQL，先 `docker compose up -d`。

**Q：改了 `ai-protocol` 但运行行为没变？**
多模块下要重新 `mvn -DskipTests install`，或者用 `mvn -pl ai-app -am spring-boot:run` 让 Maven 先构建依赖模块。

**Q：流式接口返回很快但只在最后一次性输出？**
客户端缓冲问题。`curl.exe` 要加 `-N`；Nginx 反代要关 `proxy_buffering`。

**Q：调用记录里没有 token 数？**
流式调用的 usage 在最后一个分片里，已经开启 `stream_options.include_usage`，但部分模型不返回，此时 token 字段为空是正常的。

**Q：想换成 DeepSeek / 本地 vLLM？**
只改 `ai-app/src/main/resources/application.yml` 的 `ai.llm.base-url`、`api-key`、`default-model`，代码不用动。

## 与 8 周计划的关系

完整计划见 [AI 学习主计划](../../AI学习主计划.md)（ai-lab 为 Java 版冻结参考，主线已切 Python；本工程保留作阶段五工程化的对照范本），本周逐日任务见 [第 1 周执行手册](第1周执行手册.md)。

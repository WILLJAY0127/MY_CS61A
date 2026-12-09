# 后端 AI 能力 8 周提升计划（对齐 Dify + 千帆 现状）

> 定位：不从训练模型开始，目标是「能独立设计、实现、调优、排障业务里的 AI 链路」。
> 技术栈：Java 17 + Spring Boot 3（WebFlux / WebClient），存储用 PostgreSQL + pgvector、Redis。
> 所有练习都落在同一个工程 `ai-lab` 里，8 周结束就是一份可演示的作品。

## 时间与节奏

- 每周投入：工作日每天 1~1.5h，周末 3~4h（约 10h/周）
- 固定节奏：周一读文档定接口 → 周二到周四写代码 → 周五补测试 + 写复盘 → 周末补漏
- 硬性要求：每个练习必须有**可观测指标**（耗时 / token / 召回率），否则等于没做
- 工具熟练度：全程用 Claude Code / Cursor / Trae 写代码，JD 已经把「熟练使用 AI 编程工具」写成硬要求

## 工程结构（第 1 周建好，后面只加模块）

```
ai-lab                       # 父 POM，只做模块聚合
├── ai-protocol       # 大模型协议封装（第1周）
├── ai-workflow       # DAG / 变量插值 / 会话记忆（第2周）
├── ai-rag            # 解析、切分、embedding、检索（第3-4周）
├── ai-gateway        # 限流、缓存、路由、成本（第5、7周）
├── ai-eval           # 评估脚本与指标（第6周）
└── ai-app            # 可执行入口：接口、过滤器、配置、落库（贯穿）
```

模块先全部建好，只有 `ai-protocol` 和 `ai-app` 在第 1 周有代码，其余按周填充。依赖方向单向：`ai-app → 能力模块 → ai-protocol`，协议层不反向依赖业务。

---

## 先对齐招聘要求（2026 在招 JD 高频项）

合并海康、字节、阿里云 ATH、吉利、中软软、Luxoft 等在招岗位要求后，硬门槛集中在下面几项：

| JD 高频要求 | 对应周 | 状态 |
| --- | --- | --- |
| Agent 编排：任务规划、工具调用、记忆与上下文、状态机 | 第 7 周 | ⚠️ 需加强 |
| Function Calling + 结构化输出 | 第 1、7 周 | ✅ |
| MCP Server / Skills 开发 | 第 2、7 周 | ➕ 已补 |
| RAG 全链路：解析 → 切分 → 混合检索 → rerank | 第 3~4 周 | ✅ |
| 评测：评测集、自动回归、bad case 闭环 | 第 6 周 | ⚠️ 需加强 |
| 稳定性与网关：限流、熔断、降级、SSE、多模型路由、成本 | 第 5、7 周 | ✅ |
| 权限隔离、多租户、内容安全、HITL 人工确认 | 第 5 周 | ➕ 已补 |
| Java 生态：Spring AI / LangChain4j（能读能改） | 全局 | ➕ 已补 |
| Docker / K8s / CI-CD | 第 8 周 | ⚠️ 需加强 |
| 一个能讲清的生产级项目（非 demo） | 第 8 周 | ✅ |
| 加分：微调 LoRA、vLLM 部署、GraphRAG、多模态 | 第 8 周选做 | 选做 |

结论：JD 不考反向传播，考的是「Agent + RAG 全链路 + 评测可观测 + 稳定性 + MCP」五件事。其中 **MCP** 和 **评测回归** 是原计划最缺的两块，已在下面对应周补齐。Java 岗会额外问 Spring AI / LangChain4j，要求是能读源码、能改，不要求从头造。

### Python 路线扩展参考（备选，不替代主线）

| 维度 | Java 岗（主线） | Python 岗（备选） |
| --- | --- | --- |
| 框架 | Spring AI / LangChain4j | LangGraph / LangChain / FastAPI |
| 编排 | 自研 DAG 执行器 | LangGraph 状态图 |
| 部署 | Spring Boot + K8s | FastAPI + uvicorn + K8s |
| 数据 | MyBatis/JPA + PG | SQLAlchemy + PG |
| 测试 | JUnit + Testcontainers | pytest + testcontainers |
| 加分项 | 高并发、网关、多租户 | vLLM 部署、微调脚本、数据管道 |

**切 Python 的三个信号**（满足两条再考虑）：目标岗位明确写「精通 Python」且是 Agent 平台团队；需要自己跑评估、微调、推理部署；团队已有 Python 服务要你接入。

**不建议切的理由**：你的存量是 Java 后端，转过去等于把已有经验打折；Java 岗数量并不少，海康、滴滴、中软软都在招。

**最小补法**：只做旁路服务（embedding / rerank / 评估脚本），不重写主线，具体见文末 Python 补充章节。

### 关于「AI 全栈」怎么看

JD 里的「AI 全栈」有两种，含义完全不同：

1. **后端为主 + AI 工具补齐前后端**（滴滴、多数中小厂）：要求后端扎实，能借助 Claude Code / Cursor 写页面、写测试、跑上线。本质是一个人交付一个业务闭环，前端只要求能跑能改
2. **端到端 AI 产品工程师**（阿里 ATH 这类）：Agent Runtime + 编排 + 评测 + 前端工作台（会话、任务视图、轨迹可视化）。本质是既要懂 Agent 内部，也要让用户看得见 Agent 在干什么

**对你的判断**：第一种可以接，后端底子 + AI 工具熟练度就够，第 8 周的 CI / K8s 正好补上「独立交付」；第二种是 5 年以上、带团队的岗位，现在不用对标准备。

简历上别写「全栈」，写「AI 应用后端 + 端到端交付能力」，更准确也更抗追问。

### AI 应用能力全景（别被 Dify 框住）

Dify 只是入口，不是方向。应用层的底座是同一套：**模型调用协议 → 检索 → 编排 → 评测 → 网关与观测**。底座不变，换场景只是换输入输出形态和延迟要求。

| 方向 | 核心能力 | 典型场景 | 位置 |
| --- | --- | --- | --- |
| ★ 对话与 RAG | 检索、重排、生成 | 知识库问答、客服 | 第 3~4 周 |
| ★ Agent 与工具 | 规划、function calling、MCP | 流程自动化、多系统操作 | 第 7 周 |
| ★ 工程底座 | 流式、限流、成本、评测、观测 | 所有线上 AI 服务 | 第 1、5、6 周 |
| 多模态理解 | OCR、版面解析、VLM | 票据/合同/图纸抽取 | 支线 A |
| 语音交互 | ASR、TTS、实时全双工 | 语音客服、会议转写 | 支线 B |
| 数据分析 | Text2SQL、代码解释器 | 报表问答、BI 助手 | 支线 C |
| 搜索与推荐 | 语义召回、排序模型 | 站内搜索、内容推荐 | 支线 D |
| 研发效能 | 代码检索、单测生成、浏览器 Agent | 研发平台、自动化测试 | 支线 E |
| 内容生成 | 图像/视频生成、风格控制 | 营销素材 | 暂不碰 |

### 支线怎么选（第 9 周起，选 1 条）

原则：选你业务里真能落地的，不要选看起来酷的。

- **A 多模态理解**：Tika/POI → 版面分析（PaddleOCR / MinerU）→ VLM 抽字段。最小练习：上传发票，输出 JSON，统计字段准确率
- **B 语音**：FunASR / Whisper 转写 → 流式 VAD → TTS 回播。最小练习：做一个可打断的语音问答，测端到端延迟
- **C 数据分析**：schema 注入 → Text2SQL → 执行校验 → 图表。最小练习：20 个业务问题，统计 SQL 正确率
- **D 搜索增强**：BM25 + 向量混合 → 重排 → 点击反馈。最小练习：用 ES 或 PG 全文 + 向量做混合检索，对比 NDCG
- **E 研发效能**：仓库分块索引 → 代码检索 → 单测生成 → 沙箱执行。最小练习：给 `ai-lab` 生成单测并跑通

所有支线都复用同一套底座（网关、评测、观测），所以你练的不是新框架，而是「同一底座 + 新输入输出」。场景迁移的成本主要在数据形态和延迟要求，不在模型调用。

### 业务映射：保险知识库场景

现有链路：Dify 里用 LLM 做意图识别 → 调业务 API 拿保单数据 → 按标准模板回答。用工程语言说，这是 **意图分类 + 槽位抽取 + 工具调用 + 模板渲染**，已经是 Agent 骨架，Dify 只是把它可视化。缺的不是 AI 能力，是评测、兜底、可观测。

**一个关键架构判断**：保险问题必须分两类，不能走同一条路。

- **事实类**（保额剩余、理赔进度）→ 必须走 API，绝不能让 RAG 回答
- **解释类**（等待期怎么算、这个险种赔不赔）→ 走条款检索，且必须带条款出处

两类混在一起用模板硬答，是幻觉和合规风险的最大来源。

| 环节 | 现状问题 | 升级做法 | 指标 |
| --- | --- | --- | --- |
| 意图识别 | LLM 单点判断，错了没人知道 | 分类体系 + 置信度阈值 + 低置信转人工 | 准确率、混淆矩阵、转人工率 |
| 槽位抽取 | 参数不全就调接口，报错给用户看 | JSON Schema 约束 + 格式校验 + 缺失反问 | 槽位 F1、平均补全轮次 |
| API 调用 | 错误码直接透出 | 错误码 → 话术映射 + 超时降级 + 幂等 | 接口成功率、降级触发率 |
| 模板回答 | 全靠模板，生硬 | 固定合规话术 + 数据填充 + LLM 只做润色 | 合规抽检通过率、幻觉率 |
| 安全 | 日志可能带完整保单号 | 脱敏 + 坐席权限 + 全链路审计 | 敏感字段泄露数（目标 0） |

**两个保险特有的坑**：

1. 合规红线：不能出现「一定能赔」「建议退保」。做成输出后置校验 + 黑名单替换，不依赖 prompt 约束
2. 数据时效：保单状态会变，缓存 TTL 要短（如 5 分钟），key 必须带保单号 + 意图 + 参数，不能只按问题文本

**与八周计划的映射**：第 7 周 function calling 就是现在「意图 → 调 API」的正式版；第 6 周评估直接套意图准确率；第 5 周网关解决 API 超时与降级。日常工作可当练习素材，不用另起炉灶。

**支线优先级**：D（条款检索增强）> A（理赔材料识别，如果涉及上传）> C（保费/理赔分析）> B（语音，仅电话客服需要）。保险条款长、术语密、同义表述多，混合检索 + 重排收益最直接。

---

## 第 1 周：协议层（直连千帆，不用 Dify）

**要搞懂**
- Chat Completion 协议：`messages` / `role`（system、user、assistant、tool）、`temperature`、`top_p`、`max_tokens`、`presence/frequency_penalty`
- 三种模式区别：普通对话、工具调用（function calling）、结构化输出（JSON Mode）
- 流式返回：SSE 分帧格式 `data: {...}`、`[DONE]` 结束标记
- 平台差异：千帆 / OpenAI 兼容模式 / 通义的鉴权与字段差异（用统一 DTO 抹平）

**练习**
1. 建 Spring Boot 工程，用 `WebClient` 封装 `LlmClient`：统一入参、超时、重试（指数退避，最多 3 次）、错误码映射
2. 实现两个接口：`POST /ai/chat`（同步）和 `POST /ai/chat/stream`（返回 `Flux<ServerSentEvent>`；对话内容必须放请求体，所以不能用 GET）
3. 记录每次调用：model、耗时、输入/输出 token、traceId，写进日志和一张调用表
4. 用 JSON Mode 做一个「抽取发票字段」的接口，强制返回结构化 JSON 并做 schema 校验

**验收**
- 终端 curl 能看到逐字流式输出，断开连接后服务端能释放资源
- 故意把 key 配错 / 超时，能触发重试并返回统一错误体
- 能说清 `temperature`、`top_p`、`presence/frequency_penalty` 分别控制什么，以及为什么通常只调一个
- 能说清楚 `temperature` 调高调低在你的场景里分别会怎样

**本周参考**
- ★ 千帆文档中心（模型服务入口）：https://cloud.baidu.com/doc/qianfan/s/1mh4su5jg
  左侧导航找「推理服务 API V2 → 对话 Chat」；文档域名近期从 WENXINWORKSHOP 迁到 qianfan，深链会变，建议用站内搜索「对话 Chat」
- ★ DeepSeek 对话补全（中文、OpenAI 兼容，最适合对照字段）：https://api-docs.deepseek.com/zh-cn/api/create-chat-completion
  DeepSeek 错误码：https://api-docs.deepseek.com/zh-cn/quick_start/error_codes
- OpenAI Chat API Reference（参数语义的权威来源）：https://platform.openai.com/docs/api-reference/chat
- MDN「使用 Server-sent events」（20 分钟，中文）：https://developer.mozilla.org/zh-CN/docs/Web/API/Server-sent_events/Using_server-sent_events
- 视频：DeepLearning.AI《ChatGPT Prompt Engineering for Developers》（约 1.5h，有中文字幕）：https://www.deeplearning.ai/short-courses/chatgpt-prompt-engineering-for-developers/

---

## 第 2 周：拆开 Dify，把画布翻译成代码

**要搞懂**
- Dify 的一条工作流本质是一个 DAG：节点 = 算子，边 = 变量传递
- 每个节点的输入输出契约：开始节点变量、LLM 节点 prompt 模板、知识检索节点 topK、条件分支、代码节点、结束节点
- 会话记忆的存法：按 `conversationId` 存最近 N 轮，超出后要么截断要么摘要
- 提示词里的 `{{variable}}` 插值、上下文拼接顺序、system 与 user 的分工

**练习**
1. 从你工作中的 Dify 应用导出一份工作流 JSON，手绘成节点图，标注每个节点的等价 Java 代码
2. 自研一个最小执行器：`Node` 接口 + `WorkflowEngine`，支持 开始 → LLM → 条件分支 → 结束 四类节点
3. 实现变量插值引擎（支持 `{{var}}`、默认值、转义），单测覆盖边界
4. 用 Redis 实现会话记忆（`conv:{id}:msgs`，保留最近 20 条，按 token 上限截断）
5. 同一批 20 个问题，分别跑 Dify 和自研流程，对比输出差异并写进复盘

**10 分钟微练习：拆一个 Skill**
1. 打开任意一个 skill 的 markdown 源文件（Trae / Claude 的 Skill、Dify 自定义工具说明都算），只回答两个问题：frontmatter 里的 description 决定了它何时被加载？正文里哪些内容是给模型看的约束？
2. 在 `ai-lab` 建 `prompts/rag-answer.md`：写清 system 约束、上下文占位符、引用格式，用代码读文件并渲染变量
3. 记一句结论：skill = 静态 prompt 包 + 触发条件；工具调用 = 动态函数描述，两者本质都是往上下文塞结构化文本

**验收**
- 能把任意一条简单的 Dify 流程用代码复现，输出差异可解释
- 能指出 Dify 哪个节点在「偷偷」做什么（比如检索节点内部的分块与 topK 默认值）

**本周参考**
- ★ Dify 官方文档（中文）：https://docs.dify.ai/zh-hans —— 只看「工作流」「知识库」两章的结构说明
- ★ Dify 源码：
  - DAG 调度：https://github.com/langgenius/dify/tree/main/api/core/workflow
  - 检索链路：https://github.com/langgenius/dify/tree/main/api/core/rag
- Learn Prompting（有中文版）：https://learnprompting.org/
- Anthropic Prompt Engineering 指南（讲得克制，没有玄学）：https://docs.claude.com/en/docs/build-with-claude/prompt-engineering/overview

---

## 第 3 周：RAG 上半场（解析 → 切分 → 向量化）

**要搞懂**
- 解析：PDF（PDFBox）、Word（POI）、Markdown 的文本抽取与噪声清理（页眉页脚、目录）
- 切分策略：固定窗口 vs 按标题/段落 vs 语义切分，`chunk_size` 与 `overlap` 的取舍
- embedding：向量维度、归一化、批量调用、失败重试
- 存储：pgvector 建表、`vector(1024)` 字段、HNSW/IVF 索引、余弦距离

**练习**
1. 上传接口：文件落盘 + 解析成纯文本 + 清洗
2. 切分器：至少实现两种策略，输出带 `docId/chunkIndex/标题路径` 的块
3. embedding 批量向量化并入库，**幂等**（同一文件重复上传不产生重复块，用内容 hash 判重）
4. 写一个 CLI 命令批量导入一个目录的文档

**10 分钟微练习：向量直觉**
```sql
SELECT 'A' AS t, '[1,0,0]'::vector <=> '[0.9,0.1,0]'::vector AS d
UNION ALL
SELECT 'B', '[1,0,0]'::vector <=> '[0,1,0]'::vector;
```
A 距离接近 0，B 约 1.41。三句话结论：embedding 把文本映射成坐标点；语义越近距离越小；检索就是找最近的点。1024 维只是数字变多，直觉完全一样。

**验收**
- 100 篇文档能入库，重复导入不翻倍
- 抽查 5 个 chunk，能说清为什么这样切、切坏的怎么调

**本周参考**
- ★ pgvector README：https://github.com/pgvector/pgvector —— 只读 Indexing 和 Operators 两节
- PostgreSQL 官方 Tutorial：https://www.postgresql.org/docs/current/tutorial.html —— 第 1~3 章够用
- ★ RAG From Scratch（LangChain 系列 + 代码仓库）：https://github.com/langchain-ai/rag-from-scratch
- Pinecone Learn（向量检索概念讲得最直白）：https://www.pinecone.io/learn/

---

## 第 4 周：RAG 下半场（检索 → 重排 → 生成）

**要搞懂**
- 召回：向量 topK、BM25 关键词检索、混合检索 + RRF 融合
- 重排：rerank 模型的作用，为什么 topK 50 → rerank → 取 5
- Prompt 拼接：上下文顺序、长度预算、引用编号、防注入的边界
- 幻觉与拒答：召回分数低于阈值时不硬答

**练习**
1. 完成问答链路：query 改写（可选）→ 召回 → 重排 → 拼 prompt → 生成 → 返回 `answer + 引用列表`
2. 实现混合检索（pgvector + pg 全文检索），用 RRF 合并结果
3. 加召回阈值拒答：「没有找到相关资料」而不是编
4. 对比实验：topK=3/5/10、加/不加 rerank、两种切分策略，各跑 20 个问题记录结果

**验收**
- 不用 Dify 跑通「上传 → 切分 → 入库 → 提问 → 召回 → 回答」全链路
- 给定一个答错的 case，能按「分块 → 召回 → 重排 → prompt」逐层定位原因

**本周参考**
- Anthropic《Contextual Retrieval》工程博客（讲清为什么单纯切分不够）：https://www.anthropic.com/news/contextual-retrieval
- RAG 原始论文（读摘要和图即可）：https://arxiv.org/abs/2005.11401
- RAG From Scratch 后半段（混合检索与重排的代码）：https://github.com/langchain-ai/rag-from-scratch
- LangChain4j RAG 文档（对照看它怎么拼 prompt、做 rerank）：https://docs.langchain4j.dev/tutorials/rag
- Spring AI RAG 文档：https://docs.spring.io/spring-ai/reference/api/retrieval-augmented-generation.html

---

## 第 5 周：工程化（后端主场）

**要搞懂**
- 流式的工程问题：SSE 断线、前端重连、首 token 延迟、背压
- 限流：令牌桶/滑动窗口，按用户、按模型两个维度
- 熔断降级：模型超时切备用模型 / 返回兜底话术
- 缓存：精确缓存（问题 hash）+ 语义缓存（向量相似度 > 0.95 命中）
- 成本：token 计价表、按天聚合、超预算告警
- 权限与安全：租户 ID 贯穿检索与缓存 key；内容安全过滤与 PII 脱敏；高风险操作走 HITL 人工确认

**练习**
1. 统一网关入口 `/ai/chat`，内部按需路由到同步/流式
2. Redis 令牌桶限流（按 uid），超限返回 429 + 剩余配额
3. 两级缓存 + 缓存命中率指标
4. 成本报表：按 model / 用户 / 天 聚合 token 与金额，提供查询接口
5. 用 JMeter 或 `wrk` 压 50 QPS，观察 P99 与错误率
6. 给检索和缓存加上租户隔离（key 带 tenantId + 过滤条件），并加一道输入内容安全校验

**验收**
- 压测下不雪崩，限流与降级可复现
- 任意一次请求都能查到：耗时、token、成本、命中了哪层缓存
- 能演示跨租户隔离：A 租户的提问检索不到 B 租户的文档

**本周参考**
- ★ Spring WebFlux 官方文档（只读 Streaming / SSE 部分）：https://docs.spring.io/spring-framework/reference/web/webflux.html
- Resilience4j 文档（重试、熔断、限流的配置项）：https://resilience4j.readme.io/docs
- Redis 官方命令文档（限流用 INCR + EXPIRE 实现，看 INCR 页即可）：https://redis.io/docs/latest/commands/incr/
- Google SRE Book（免费在线，稳定性思维，按需翻章节）：https://sre.google/sre-book/table-of-contents/

---

## 第 6 周：评估与可观测

**要搞懂**
- 离线评估集怎么造：真实问题 + 标准答案 + 相关文档标注
- 指标：检索 recall@k、答案相关性、忠实度（faithfulness）、拒答准确率
- LLM-as-judge 的用法与偏差（评分要固定 prompt、固定模型、抽样人工校验）
- 观测：Micrometer + Prometheus 指标命名，traceId 贯穿调用链

**练习**
1. 造 50 条评估集（JSON：question / ground_truth / relevant_doc_ids）
2. 写评估 runner：跑端到端 → 计算 recall@5、答案正确率（先人工打分 20 条，再用 LLM 打分对比一致性）
3. 接入 `llm_calls_total`、`llm_latency_seconds`、`tokens_total`、`cache_hit_ratio` 指标 + /actuator/prometheus
4. 用一次参数变更（改 chunk_size）跑前后评估，输出对比表
5. 把评估集固化为回归基线：每次改动自动跑全量，输出与上次的指标 diff

**验收**
- 改一个参数，10 分钟内能拿到「变好还是变坏」的量化结论
- 从日志 traceId 能还原一次完整调用（解析 → 检索 → 生成）
- 能说清某次改动让哪个指标动了多少、为什么动

**本周参考**
- ★ RAGAS 文档（recall / faithfulness 的定义，Java 侧照着实现简化版）：https://docs.ragas.io/
- RAGAS 论文：https://arxiv.org/abs/2309.15217
- LLM-as-a-Judge 论文（MT-Bench）：https://arxiv.org/abs/2306.05685
- Micrometer 文档：https://docs.micrometer.io/micrometer/reference/
- Prometheus 文档：https://prometheus.io/docs/introduction/overview/
- Grafana 文档：https://grafana.com/docs/

---

## 第 7 周：Agent 编排 + MCP + 多模型路由

**要搞懂**
- 路由策略：按任务类型（长文/代码/闲聊）、按成本、按可用性（健康检查 + 故障转移）
- function calling 循环：模型返回 tool_calls → 本地执行 → 结果回填 → 再调模型，直到给出最终答案
- 工具注册与 schema 描述写法（描述质量直接决定模型选不选得对）
- MCP 协议：为什么成为工具接入的事实标准，resources / tools / prompts 三类能力，stdio 与 HTTP 两种传输
- 结构化输出：JSON Schema 约束 + 校验失败重试，比 prompt 里写「请返回 JSON」可靠
- 长链路状态机：多步任务中途失败怎么续跑，而不是从头再来
- 记忆分层：短期会话 / 长期向量记忆 / 实体记忆

**练习**
1. 配置化路由：千帆 / OpenAI 兼容 / 本地模型（ollama 起个 qwen），支持权重、超时、故障转移
2. 实现 2 个工具（如 查订单、查物流）并在 5 轮内收敛的调用循环，带最大轮数与失败兜底
3. 给 Agent 加短期记忆 + 工具结果缓存
4. 把上面 2 个工具封装成 MCP Server（stdio 与 HTTP 各一版），能被支持 MCP 的客户端直接加载
5. 工具入参用 JSON Schema 校验，不合法时把错误信息回填给模型重试一次

**验收**
- 手动把主模型配错，请求自动切到备用模型且用户无感
- 工具调用失败时有合理兜底，不会死循环、不会把异常栈吐给用户
- 能讲清 MCP 与 function calling 的关系：前者是工具的接入协议，后者是模型调用工具的方式

**本周参考**
- ★ Anthropic《Building effective agents》（讲清什么时候不该用 Agent）：https://www.anthropic.com/engineering/building-effective-agents
- ★ 12-Factor Agents（工程落地清单，比论文实用）：https://github.com/humanlayer/12-factor-agents
- OpenAI Function Calling 指南（工具 schema 的写法）：https://platform.openai.com/docs/guides/function-calling
- ReAct 论文（「思考-行动-观察」循环的来源）：https://arxiv.org/abs/2210.03629
- MCP 官方文档（协议与三种能力）：https://modelcontextprotocol.io/

---

## 第 8 周：收敛成作品 + 复盘

**练习**
1. 整理 `ai-lab`：README（背景、架构图、接口说明）、`docker-compose.yml`（app + pgvector + redis）、curl/Postman 示例
2. 补关键单测与一个端到端集成测试（Testcontainers 起 pg + redis）
3. 补 K8s 部署（Deployment + Service + ConfigMap）与一条 CI 流水线（构建 → 测试 → 镜像）
4. 写复盘：解决了什么问题、三组指标对比（延迟 P99、单次 token 成本、召回率）、踩过的坑
5. 提炼简历 3 条（见下方模板）

**验收**
- 别人照 README 30 分钟内能跑起来
- 你能对着架构图讲 10 分钟，讲清每个模块为什么这样设计
- 能用 STAR 讲清一个案例：你负责哪个模块、遇到什么技术问题、指标从多少到多少

**本周参考**
- vLLM 文档（只读 Quickstart 和 PagedAttention 概念）：https://docs.vllm.ai/
- Ollama 文档（本地起个 qwen 就能测）：https://ollama.com/
- ★ Karpathy《Intro to LLMs》（1 小时视频，理解 token / 上下文 / 推理成本）：https://www.youtube.com/watch?v=zjkBMFhNj_g
- 3Blue1Brown 的 Transformer 可视化（30 分钟建立直觉）：https://www.youtube.com/watch?v=wjZofJX0v4M

---

## 简历成果模板（按你的实际数据填）

- 自研轻量 RAG 服务（Spring Boot + pgvector），替代 Dify 知识库链路，召回率 recall@5 由 __% 提升至 __%，P99 延迟从 __ms 降至 __ms
- 设计统一 AI 网关：多模型路由 + 故障转移 + 两级缓存，单次调用成本下降 __%，模型故障自动切换耗时 < __ms
- 搭建离线评估体系（50 条评估集 + LLM-as-judge），参数调优从「凭感觉」变为「看指标」，迭代周期由 __ 缩短至 __

---

## 避坑清单

1. **不要先啃深度学习数学**。顺序：协议调用 → RAG → Agent → 工程稳定性 → 推理/微调原理
2. **不要只交 Dify 画布当成果**。结论要能落到自己的代码和指标上
3. **不要跳过评估**。没有评估的调参就是玄学，也是面试里最容易被追问穿的地方
4. **不要一上来就上 Milvus/ES**。先 pgvector 跑通，量级到了再换
5. **流式一定要早做**。后期再补会把接口和前端都重写一遍

## 阶段映射（对应三个月的成长路径）

| 时间 | 本计划覆盖 | 对应能力 |
| --- | --- | --- |
| 第 1~4 周 | 协议 + Dify 解构 + RAG 全链路 | 阶段 1：看懂黑盒并复刻 |
| 第 5~6 周 | 网关、限流、缓存、成本、评估观测 | 阶段 2：AI 后端工程化 |
| 第 7 周 | Agent 编排 + MCP + 多模型路由 | 阶段 3 路线 A 的入门 |
| 第 8 周 | 作品化与复盘 | 阶段 4：形成简历成果 |

**选做（第 8 周之后，按需）**：用 vLLM 本地部署 Qwen 跑一遍推理服务，观察并发与 KV Cache 对吞吐的影响；用 LoRA 对一个小任务做一次微调体验，理解 SFT 数据格式即可，不必深究训练细节。

---

## 补充：Python / FastAPI 要不要学？怎么放位置

**结论：不另开一条主线，作为「读源码 + 补生态」的辅助工具，占用约 20% 的时间。**

理由：主线业务代码用 Java 更贴合你的工作（Spring Boot + LangChain4j/Spring AI 已经能覆盖协议调用、RAG、工具调用）。但 AI 生态的事实标准在 Python——RAGAS（评估）、vLLM（推理部署）、sentence-transformers（本地 embedding/rerank）、各种开源 RAG 项目和论文复现，基本都是 Python。你不需要用它写业务，但需要**能读懂、能改、能跑**，否则第 6 周的评估和第 8 周的选做会卡住。

### 三个真实会用到它的地方

| 场景 | 为什么绕不开 Python |
| --- | --- |
| 第 6 周评估 | RAGAS 是 Python 库，指标定义和评估集格式都按 Python 生态走 |
| 本地 embedding / rerank | `sentence-transformers`、`BAAI/bge-reranker` 只有 Python 开箱即用 |
| 第 8 周选做 | vLLM、LoRA 微调脚本全是 Python |

### 与 Java 的对照（会 Java 就是换个写法）

| 能力 | Java 侧 | Python 侧 |
| --- | --- | --- |
| HTTP 调用模型 | WebClient | `httpx` / `requests` |
| 流式输出 | SseEmitter / Flux | FastAPI `StreamingResponse` |
| 结构化输出 | Jackson + JSON Schema | `pydantic` |
| 向量库 | JDBC + pgvector | `psycopg` / SQLAlchemy / `faiss` |
| 单测 | JUnit | `pytest` |
| 依赖与环境 | Maven | `uv` / `venv` + `pip` |

### 最小学习路径（不单独占周，嵌在第 6 周前后）

1. **语法速通（约 4h）**：类型注解、`dict/list`、f-string、`with`、模块导入、虚拟环境。有 Java 基础这部分很快，别买课。
2. **FastAPI 半天**：跑一个 `POST /chat`，再加一个 SSE 流式接口，对照你第 1 周的 Java 实现看差异。
3. **调模型 + 结构化输出**：`httpx` 调千帆，`pydantic` 定义返回结构，体会「20 行跑通」的生态优势。
4. **跑通评估**：用 RAGAS 对你第 4 周产出的问答结果跑一遍 recall / faithfulness，输出和你 Java 自研评估脚本对比。
5. **起一个本地 embedding 服务**：`sentence-transformers` + FastAPI 包成 HTTP 服务，让 Java 侧通过 HTTP 调用（这是最实用的形态：Python 当模型侧边车，Java 当业务主体）。

### 验收标准

- 能看懂一个开源 AI 项目的 quickstart 并改跑通（不要求读懂全部源码）
- 能在 30 分钟内起一个本地 embedding/rerank HTTP 服务，并让 Java 服务调通
- 能自己改 RAGAS 评估脚本的指标和数据集格式

### 什么时候才值得深入

只有两种情况：需要做**模型微调/推理部署**，或团队明确要 Python 技术栈。否则长期停在「能读能改能跑」，把深度留给 Java 侧的工程化和架构。

**避坑**：不要因为「AI 用 Python」就把第 1~5 周的练习改成 Python 重写一遍，那是重复劳动；Python 只在生态确实只有它的时候切入。

---

## 补充：PostgreSQL / pgvector 从 MySQL 迁移速查

**结论：这不是新知识，是语法迁移。半天能上手，真正的成本在索引调优，而不在入门。**

### 半天上手路径

1. `docker compose up -d` 起库（`ai-lab` 里已配好 pgvector:pg16），进入命令行：
   `docker exec -it ailab-postgres psql -U ailab -d ailab`
2. 只跑三件事：`\dt` 看表、`\d kb_chunk` 看结构、`\q` 退出
3. 手写三条 SQL：插文档（含唯一冲突重试）、插 chunk（带向量）、top5 检索
4. 把 MySQL 的连接串与方言改过来，跑一次建表 + 增删改查

### 语法对照表

| MySQL 习惯 | PostgreSQL 写法 |
| --- | --- |
| `AUTO_INCREMENT` | `BIGSERIAL` / `GENERATED ALWAYS AS IDENTITY` |
| 反引号 `` `col` `` | 双引号 `"col"`；不加引号会折叠成小写 |
| `LIMIT 0,10` | `LIMIT 10 OFFSET 0` |
| `ON DUPLICATE KEY UPDATE` | `ON CONFLICT (col) DO UPDATE SET ...` |
| `INSERT IGNORE` | `ON CONFLICT DO NOTHING` |
| `IFNULL(a,b)` | `COALESCE(a,b)` |
| `GROUP_CONCAT` | `STRING_AGG(col, ',')` |
| `NOW()` 带时区问题 | `now()` 返回 `timestamptz`，统一用 `TIMESTAMPTZ` |
| 布尔用 `tinyint(1)` | 原生 `boolean` |
| `JSON` | 优先 `JSONB`（可索引、可查询） |
| DDL 无法回滚 | DDL 在事务内，可以 `ROLLBACK`（调试很方便） |
| 大小写不敏感 | 标识符大小写敏感（未加引号时统一小写） |

### pgvector 只需要记 4 件事

```sql
-- 1. 列类型：维度必须和 embedding 模型一致
embedding vector(1024)

-- 2. 距离操作符：<=> 余弦、<-> 欧氏、<#> 负内积（返回负数，容易被排序方向坑）
-- 3. 索引：HNSW + 对应距离的 ops 类
CREATE INDEX ON kb_chunk USING hnsw (embedding vector_cosine_ops);
-- 4. 检索：按距离排序取前 k
SELECT id, content, 1 - (embedding <=> ?::vector) AS score
FROM kb_chunk
ORDER BY embedding <=> ?::vector
LIMIT 5;
```

Java 侧最省事的传参方式：把向量拼成 `"[0.1,0.2,...]"` 字符串，SQL 里 `?::vector` 强转，不用引第三方类型库。

### 三个必须提前知道的坑

1. **维度对不上直接报错**：千帆 Embedding-V1 是 384 维（以控制台文档为准），`bge-large-zh` 是 1024 维，改模型必须同步改建表语句
2. **数据量少时不要建 HNSW**：几千条以内顺序扫描更快，索引反而拖慢写入
3. **`<#>` 返回负内积**：混合检索打分时最容易写反排序方向，用 `<=>` 更稳妥

### 与计划的衔接

| 时间 | 做法 |
| --- | --- |
| 第 3 周入库 | 先用暴力检索（不建索引），把幂等和切分跑对 |
| 第 4 周检索 | 数据量上千后再建 HNSW，对比建索引前后的 P99 |
| 第 5 周压测 | 调 `hnsw.ef_search` 换召回率与延迟，记进成本/性能报表 |

### 验收标准

- 能不看文档写出「建表 + UPSERT + 向量 topK 检索」三条 SQL
- 能解释 `<=>`、`<->`、`<#>` 的区别，并说清排序方向
- 能判断当前数据量该不该建索引，并用耗时数据证明

## 全局参考与阅读原则

**中文开源教程**（系统性补课用，别一开始就啃）
- Datawhale `llm-universe`（应用层实战）：https://github.com/datawhalechina/llm-universe
- Datawhale `self-llm`（部署与微调，第 8 周选做再看）：https://github.com/datawhalechina/self-llm
- 千帆「应用开发 / 知识库」文档：https://cloud.baidu.com/doc/qianfan/s/hmh4stph5
- 阿里云百炼（Model Studio）文档：https://help.aliyun.com/zh/model-studio/

**Python 侧**（仅按补充章节使用）
- FastAPI 官方教程（中文）：https://fastapi.tiangolo.com/zh/
- uv 环境管理：https://docs.astral.sh/uv/
- RAGAS 文档：https://docs.ragas.io/
- sentence-transformers 文档：https://sbert.net/

**阅读原则**
1. 官方文档优先于博客和视频，视频只用来建立直觉
2. 每周只锁定 2 个资源，其余等卡住时再查，不要收集链接
3. ★ 标记的必看，其余按需；不系统学深度学习
4. 文中只写官方入口，具体文章路径可能变动，以站内搜索为准

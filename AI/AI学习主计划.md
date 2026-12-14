---
title: AI 学习主计划（Python Agent 主线 · 12 周）
tags:
  - 类型/方法
  - 领域/LLM应用
  - 领域/Agent
  - 领域/RAG
  - 场景/求职准备
  - 状态/进行中
created: 2026-12-14
updated: 2026-12-14
status: 进行中
---

# AI 学习主计划：Python Agent 主线（12 周）

> **一句话结论**：以 Python + LangGraph 为主线，12 周跑通「工程习惯 → RAG+评估 → LangGraph 编排 → MCP → 工程化可观测」全链路；每阶段必须有**可运行产物 + 可量化数字 + 失败修复记录**，三者缺一不算通过。**主线练习项目是「个人知识复习 Agent」**——用你自己每天生成的学习文档当语料和题库，每学完一个阶段往里加一层；养老 Agent 骨架降为备选场景参考。Java 的 `ai-lab` 冻结为后端工程化参考，`model-lab` 作为模型工程支线并入。本文件是 AI 学习的**唯一入口**，旧的两份计划（8 周 Java 计划、养老 Agent 路线）已合并归档。

---

## 〇、决策记录与存量处理（先读，避免来回跳）

### 为什么是 Python 主线

- **决策日**：2026-12-14，从原 Java 主线（`AI后端能力8周提升计划.md`）切换到 Python 主线。
- **依据**：Agent 编排的事实标准是 LangGraph（Python），RAGAS 评估、MCP SDK、Langfuse 可观测全在 Python 生态；面试高频锚点（State/Node/Edge、checkpointer 恢复、MCP 协议分层）用 Python 练最直接，不用经过 LangChain4j 的二次封装。
- **沉没成本怎么处理**：`ai-lab` 第 1 周的 Java 代码**不删**，冻结为「后端级健壮性参考」——它的重试退避、traceId 贯穿、调用观测落库、结构化输出校验（422）是范本，阶段五工程化时对照着在 Python 侧复现。**不再往 `ai-lab` 写新代码**。
- **不并行**：本计划是 AI 这条线的唯一主线，不再同时维护 Java 版的第 2~8 周。

### 三份旧计划去重合并对照表

| 旧文档 | 状态 | 精华吸收到本计划的哪里 |
| :--- | :--- | :--- |
| `AI后端能力8周提升计划.md`（原 Java 主线） | **已删除**（精华已吸收） | 保险业务场景映射（阶段二）、工程化纵深/差异化（阶段五）、pgvector 速查（阶段二）、支线选择框架（阶段五后）、Python 最小学习路径（阶段一） |
| `养老Agent练习路线.md` | **已删除**（精华已吸收） | 深度学习必学/选学拆分（前置）、LangGraph 1.x API 对照（阶段三）、「明确别碰」清单（阶段三）、Dify 限时纪律（阶段三）、图设计（阶段三） |
| `养老Agent最小骨架.md` | **保留**，已迁至 `AI/副线与参考/养老Agent最小骨架.md` | **备选场景**参考（问答型 `retrieve/llm_call/tool_node` 骨架），主线项目改用复习 Agent |
| `知识库入库流水线.md` | **新建保留**，在 `AI/知识库入库流水线.md` | 阶段二起步代码（.md → 带 h1/h2 metadata 的可检索片段），复习 Agent 的数据地基 |
| `AI/副线与参考/ai-lab/第1周执行手册.md` | **冻结参考** | 阶段五对照迁移工程化实现 |
| `AI/副线与参考/model-lab/README.md` | **并入为支线** | 阶段五后的模型工程支线 |

> 被删除的旧计划文件已移入回收站，如需找回可在桌面回收站手动还原。

### 并行线与节奏（防止超载）

你手上已有：部署阶段 A/B、Linux 运维、Spring 基础、架构书、业务架构 12 个月案。**AI 这条线每周 10–12h 是上限，和其他线错开，不叠加。** 某周其他线占用多，AI 这周只做「读本周依赖的文档 + 写失败记录」，不硬推进度。宁慢勿断，比同时推 5 条线全部推不动强。

---

## 一、总览

| 阶段 | 周次 | 主题 | 核心产出 | 面试锚点 |
| :--- | :--- | :--- | :--- | :--- |
| 前置 | W0 | 深度学习直觉（必学 5 条） | 白板 5 分钟讲通 RAG 链路 | 幻觉来源、Attention 为何 O(n²) |
| 一 | W1–W2 | 工程习惯 + LLM 直觉 | 分层项目骨架 + `LlmClient` | token/上下文预算、幻觉来源 |
| 二 | W3–W5 | RAG 全链路 + 评估闭环 | 带指标的 RAG 应用 + 评估报告 | Recall@k vs Faithfulness 归因 |
| 三 | W6–W8 | LangGraph 编排 + 状态持久化 | 多轮 Agent（RAG + 工具 + checkpointer） | State/Node/Edge、条件边、thread_id |
| 四 | W9–W10 | Tool Calling 深度 + MCP | 双传输 MCP Server | MCP vs Function Calling 边界 |
| 五 | W11–W12 | 工程化 + 可观测 + 面试收敛 | 容器化 + trace + 项目陈述稿 | 死循环熔断、成本、3 分钟讲项目 |
| 支线 | 选做 | 模型工程（model-lab） | 本地推理/embed/量化报告 | 「什么时候值得加 rerank / 上 vLLM」 |

**贯穿原则**：每阶段结束必须有「可运行的东西 + 可量化的数字 + 可讲述的失败修复」，三者缺一不算通过。**「失败与修复记录」是面试价值密度最高的动作**——它逼你诚实验收是否真跑通，同时为第 11–12 周的陈述积累素材。统一放 `AI/notes/weekN.md`，格式：哪一步没跑通 → 官方文档哪句话帮你定位 → 最后怎么改。

---

## 主项目 · 个人知识复习 Agent（贯穿全程）

> 这是 12 周的**主线练习项目**：用你自己每天生成的学习文档（带 frontmatter / tags / 标题层级）当语料和题库，做一个「指定部分复习 / 随机抽查」的对话式复习 Agent。每学完一个阶段就往里加一层。

**为什么选它当主项目**（而不是养老 Agent）：你每天都会用，数据是自己的真实文档，持续动力远强于假设场景；面试能讲「我自己用了两个月，复习了 N 张卡，判分准确率从 X 调到 Y」——**真实使用数据是面试里最稀缺的证据**。养老 Agent 骨架保留为备选场景参考。

### 核心设计判断（5 条，跑偏就回来对照）

1. **复习 = 主动回忆 + 反馈校正，不是重读文档**。系统主干是「出题 → 作答 → 判分 → 调度下次」，文档是题库的原料，不是复习界面本身。
2. **「复习某个部分」用元数据精确过滤，不靠向量猜**。按 `title_path` / `tags` / `h1` 过滤（如 `metadata["h1"] == "Agent"`）；向量检索只适合「我记得有个概念但想不起在哪」。你的文档有 tags 和标题层级，是现成的分区键。
3. **「随机」= 加权随机，不是均匀随机**。到期卡（`next_review_at <= now`）优先，不足再按「掌握度低 + 久未复习 + 上次答错」加权补足。均匀随机会把滚瓜烂熟的卡反复抽出来——随机性只是表象，调度策略才是内核。
4. **判分用 LLM-as-judge，但 prompt 必须版本化固定 + 抽样人工校验**。判分 prompt 存成文件、版本化，不能每次换措辞（否则分数不可比）；每 20 次判分抽 2–3 次自己看一眼——LLM 判分偏松是常态，发现系统性偏差就调 prompt，不是调分数。
5. **调度先用 SM-2，不一开始上 FSRS**。SM-2 够简单、效果够好；先跑两周看 `review_count` / `last_quality` 的分布，再决定要不要换 FSRS。**没有数据就调参是瞎调。**

### 数据模型（三张表，卡与状态分离）

| 表 | 关键字段 | 说明 |
| :--- | :--- | :--- |
| `document_chunk` | `chunk_id`, `doc_path`, `title_path`（如 `Agent/工具调用/MCP`）, `tags`（继承 frontmatter）, `content`, `embedding` | 从文档切出的知识片段，入库流水线产出 |
| `card` | `card_id`, `chunk_id`(FK), `question`, `answer`(参考答案/要点), `card_type`(问答/填空/选择/解释), `created_at` | 一个 chunk 对应多张卡；内容相对稳定 |
| `review_state` | `card_id`(PK,FK), `ease_factor`, `interval_days`, `next_review_at`, `last_quality`(0–5), `review_count` | 每张卡的复习状态，高频变化 |

**关键设计**：`card` 和 `review_state` 分开。卡片内容稳定、复习状态高频变化，混在一起会让更新变重。

### 与各阶段的映射（每学完一阶段往里加一层）

| 主计划阶段 | 在复习 Agent 里加什么 | 阶段产出 |
| :--- | :--- | :--- |
| 一（LlmClient） | 出题 + 判分两次模型调用，练结构化输出和 token 记录 | 能从一个 chunk 出 1 题并判出 0–5 分 |
| 二（RAG + 评估） | 跑通入库流水线；按 `h1` 过滤取 chunk；自建 20 题评估集看出题/检索质量 | 知识库可按主题取卡，`context_recall` / `faithfulness` 有数字 |
| 三（LangGraph） | 复习流程画成状态图：`parse_intent → fetch_cards → ask → judge → schedule`；`thread_id` = 一次复习会话 | 能对话式复习，会话可恢复、可中断续跑 |
| 四（MCP） | 把 `get_due_cards(topic)`、`record_answer(card_id, quality)` 封装成 MCP Server（stdio + HTTP） | 任意支持 MCP 的客户端能触发复习 |
| 五（可观测） | 记录每次复习的耗时 / token / 判分分布，接入 Langfuse；定位「哪类题最容易判错」 | trace 可查 + 真实使用数据 |

### 分阶段里程碑（MVP 优先跑通链路）

| 里程碑 | 做什么 | 验收 |
| :--- | :--- | :--- |
| MVP（阶段二末） | 入库 + 手动指定 topic 实时出题 + CLI 问答 + LLM 判分 + 写 `review_state`（固定间隔 1 天） | 能对 1 个 topic 连续复习 5 题，分数被记录 |
| 调度（阶段三） | 加 SM-2：到期卡优先 + 加权随机补足 | 同一张卡答对后间隔递增，答错归 1 天 |
| 题库（阶段三/四） | 入库时批量预生成 2–3 张卡/片段，人工删低质量卡 | 每个 chunk 有 2–3 张卡，题库可浏览 |
| Agent 化（阶段四） | LangGraph 图 + 自然语言交互 | 说「随机抽 3 个 Agent 的题」能正确执行 |
| Web 化（阶段五，可选） | FastAPI + 简单前端 | 浏览器里能复习 |

> **MVP 关键取舍**：第一版**不做**预生成题库、**不做** SM-2。先用「实时出题 + 固定间隔 1 天」把「出题→作答→判分→记录」链路跑通。链路通了，加调度和题库都是增量；链路没通就加调度，会在两个模糊变量之间反复调试。

---

## 前置 · 深度学习直觉：必学 5 条 + 选学 + 直接跳过

> 不删，拆成三档：必学（有验收）、选学（转 ML 岗才补）、直接跳过（应用向永不碰）。必学有明确验收，且每一条都要求能说出「它和我做 RAG/Agent 有什么关系」——说不出关系的归选学或跳过。目标是面试能讲清原理，但不把时间耗在只有 ML 工程师才考的推导上。（此条已固化为长期约束）

### 必学（约 6–8h，面应用/Agent 岗的下限，W0–W1 完成）

**1. Self-Attention / Transformer**
- 验收到什么程度：不用公式讲清 Q/K/V 各在做什么；为什么 Attention 让每个 token 能直接看到全局（对比 RNN 逐步传递）
- 和你工作的关系：Attention 是 O(n²) → 序列越长越慢越贵 → 这就是 RAG 要分块、不能把整个知识库塞进上下文的根本原因；长序列「中间遗忘」→ 检索结果排序有讲究
- 看什么（链接已验证 2026-12-14；2024 春课名是《生成式人工智能导论》，不是《机器学习》，经典 Self-Attention 详解挂在该页 Extra Materials）：
  - 官方课程主页（视频 + 课件 PDF + YouTube 直链，一页搞定）：https://speech.ee.ntu.edu.tw/~hylee/genai/2024-spring.php
  - 入门·第10讲「今日的语言模型是如何做文字接龙的 — 浅谈 Transformer」：YouTube https://youtu.be/uhNsUCb2fJI ／ B 站 https://www.bilibili.com/video/BV1Ub421a7dD/
  - 经典详解（Self-Attention 讲透在这里）·Transformer（上）https://youtu.be/n9TlOhRjYoc ／（下）https://youtu.be/N6aRv06iv2g
  - 那讲的课件 PDF（即文字版）：https://speech.ee.ntu.edu.tw/~hylee/genai/2024-spring-course-data/0503/0503_transformer.pdf
  - 完整文字版教程（不想看视频就读它）：https://github.com/datawhalechina/leedl-tutorial
  - 文字 ↔ 视频对照表（跳着看）：https://datawhaler.feishu.cn/sheets/YVTHsOKoWh44EgtA11bcUMSQnsd

**2. Embedding / 向量语义**
- 验收到什么程度：讲清「语义相近的文本向量相近」、相似度怎么比（余弦）
- 和你工作的关系：RAG 为什么能语义检索而不是关键词匹配；换 embedding 模型必须重建索引（维度不同）；中英文要用对应 embedding
- 看什么：LangChain embedding 文档 + 李宏毅讲词向量

**3. Tokenization**
- 验收到什么程度：知道文本进模型前被切成 token；1 token ≈ 0.75 英文词 / 1~2 汉字
- 和你工作的关系：上下文窗口的「k tokens」能装多少中文；prompt 写一堆却超 token；计费按 token
- 看什么：OpenAI tokenizer 演示

**4. 幻觉与上下文窗口的来源**
- 验收到什么程度：讲清模型是「预测下一个 token」，没有事实库，所以会编；上下文窗口是能看到的 token 上限
- 和你工作的关系：RAG 的本质 = 把事实塞进上下文让模型基于事实预测；「资料里没有就拒答」必须靠约束，模型本身不知道自己不知道
- 看什么：OpenAI / Anthropic 的 prompt guide 里关于幻觉的部分

**5. 训练 vs 推理 vs 微调 vs RAG**
- 验收到什么程度：一张表说清各自解决什么问题、什么时候用哪个
- 和你工作的关系：为什么你的场景选 RAG 而不是微调（数据量、成本、更新频率）
- 看什么：任意一篇对比文章，或吴恩达《AI for Everyone》相关讲

**必学总验收**：合上资料，能在白板上 5 分钟画出「用户问题 → embedding → 相似度检索 → 塞进 prompt → 模型预测 token → 输出」这条链路，每一步标上「为什么需要、不做会怎样」。

### 选学（面 ML/算法岗才补，按需，无截止，不占主线排期）

反向传播/梯度下降推导、LayerNorm vs BatchNorm 细节、优化器选择、正则化数学、偏差-方差分解、位置编码具体形式（RoPE/ALiBi）。用到再查。

### 直接跳过（应用向永不深究，看到推导就跳）

> 做业务 RAG/Agent 用不到。卡在这里就是在耗主线时间，不如拿去做项目。
- 数学推导：矩阵求导、反向传播/梯度下降的公式推导、注意力 Q/K/V 的数学形式
- 模型训练底层：预训练流程、分布式训练、GPU 集群、权重初始化、量化底层算法
- 无关生成方向：GAN、扩散模型（Diffusion）的公式细节（你做文本，不做图像/视频生成）
- 传统 ML 底层：SVM、决策树、贝叶斯等的推导与手动调参（不做传统模型训练）
- 复杂调参与证明：超参搜索、正则化数学、偏差-方差分解的证明

### 材料取舍

- 李宏毅的课**不要全看**，视频量极大。只看 Transformer / Attention / 词向量三讲。上面已钉死并验证（2026-12-14）；万一链接失效，以官方主页 `https://speech.ee.ntu.edu.tw/~hylee/` 为准重新搜，别信第三方搬运的旧课号。
- 必学**不要求做题、不要求推导**，要求「能用自己的话讲出来 + 关联到工作」。发现自己在背公式就是跑偏了。

---

## 阶段一 · 工程习惯与 LLM 直觉（W1–W2）

**目标**：从「写脚本」过渡到「写可维护 Agent 工程」，建立 5 个基础直觉。

**动作**：
1. 用 uv 建 `agent-lab` 项目，目录分层：`app/`（入口）、`graph/`（编排）、`tools/`（工具）、`rag/`（检索）、`eval/`（评估）。不把所有代码塞进 `main.py`。
2. 用 Pydantic 定义工具输入输出 Schema——这是防模型幻觉参数的第一道防线。
3. 写最小 `LlmClient`：支持同步 + 流式两种调用，每次记录 model、latency、输入/输出 token。（`ai-lab` 第 1 周的 Java 版是参照范本，功能对齐即可。）
4. 理解 5 个概念：token 与上下文预算、temperature/top_p、function calling 的本质、幻觉的来源、RAG 与微调的适用边界（即前置必学的第 3/4/5 条）。
5. 用 Dify 当试验场（发挥你已有优势）：先在 Dify 里拖拉拽搭一个「问答 + 知识库」应用跑通，亲手看它的提示词编排、知识库切分、工作流节点怎么串——再回到 Python 代码里理解每一步底层在做什么。先有体感再写代码，不要反过来先啃文档。

**Python 基础速通**（你是 Java 后端，卡住你的大概率不是 LangGraph 而是 Python）：类型注解、装饰器、`dict` 当对象用、异步。只读官方中文文档「教程」章（`https://docs.python.org/zh-cn/3/tutorial/`），不读语言参考全文。**官方文档是速查和验证工具，不是从第一页读到最后一页的教材。**

**验收（面试向）**：
- 能用自己的话讲清：「token 是计费和上下文窗口的硬约束，Agent 工程师的核心工作之一就是做上下文预算。」
- 能解释：「模型输出的是 token 概率分布，没有事实库，所以 RAG 的本质是把事实塞进上下文，让模型基于事实做预测。」
- 代码产出：分层清晰的 Python 项目骨架 + 带结构化输出的 `LlmClient`。

**资料**：

| 资料 | 链接 | 用它做什么 |
| :--- | :--- | :--- |
| uv 官方文档 | `https://docs.astral.sh/uv/` | 建项目、管依赖、锁版本。读 "Projects" 和 "Working on projects" 两页 |
| Pydantic 官方文档 | `https://docs.pydantic.dev/latest/` | 定义工具 Schema。重点看 `model_validate` / `field_validator` |
| OpenAI Tokenizer 演示 | `https://platform.openai.com/tokenizer` | 亲手输入中英文看 token 怎么切、数量怎么算 |
| OpenAI《Building agents》 | `https://developers.openai.com/tracks/building-agents` | 读 "Core concepts"：模型、工具、状态/记忆、编排四个原语 |
| Dify 官方文档 | `https://docs.dify.ai` | 你已有经验，按需查 Quick Start / Concepts / Tutorials；拖拉拽跑通问答+知识库后回 Python 理解底层（✅ 已访问 2026-12-14） |

---

## 阶段二 · RAG 全链路与评估闭环（W3–W5）

**目标**：跑通 RAG，并用指标证明它 works，能从指标反推故障层。

**动作**：
1. **朴素 RAG 管道**：文档解析 → 切分 → Embedding → 向量检索 → 拼接 → 生成。向量库用 Chroma（单机，先跑通）或 pgvector（要练 SQL 用这个），不上集群。**起步代码直接用 [知识库入库流水线](file:///d:/myfile/MY_CS61A/AI/知识库入库流水线.md) 里的 `ingest.py`**——两段式 Markdown 切分（按标题 → 限长）+ Chroma 落盘 + 保留 `h1/h2/source` metadata，跑通它的三条验收就算数据地基成型。
2. **建 20–30 条 golden set**：每条标注 `question`、`ground_truth`、`relevant_chunk_ids`。
3. **分开算两组指标**：
   - 检索侧 `context_recall`（Recall@k）——gold chunk 是否出现在 top-k，这是检索的天花板；
   - 生成侧 `faithfulness`——答案是否忠实于检索到的 context。
4. **做一次归因实验**：调分块大小或 top-k，跑同一批问题，记录指标变化。

**语料锚点（主项目用你自己的文档）**：阶段二的 RAG 语料，直接用你 `杂的文/` 和 `AI/` 下自己写的学习文档——它们本来就带 frontmatter tags 和标题层级，正好是「按部分过滤取卡」的分区键。golden set 就出 20–30 道关于你自己文档的题，标 `relevant_chunk_ids`。

> **备选业务场景（养老/保险，原 8 周计划精华，不做主线但面试可讲架构判断）**：想换真实业务语料练「事实类 vs 解释类分流」时，用保险条款/长护险政策——事实类（保额剩余、理赔进度）必须走 API，绝不能让 RAG 回答；解释类（等待期怎么算、赔不赔）走条款检索且带出处。两类混答是幻觉和合规风险的最大来源。**这个判断对复习系统同样成立**：有标准答案的事实（如某概念的定义）走卡片记忆/元数据过滤，不要让模型现场编。

**pgvector 速查**（若选 pgvector，从原 8 周计划吸收，避免踩维度/索引的坑）：
- 列类型 `embedding vector(1024)`，维度必须和 embedding 模型一致（千帆 Embedding-V1 是 384 维，`bge-large-zh` 是 1024 维，改模型必须同步改建表）；
- 距离操作符：`<=>` 余弦、`<->` 欧氏、`<#>` 负内积（返回负数，混合打分最容易写反排序方向，用 `<=>` 更稳妥）；
- 数据量几千条以内**不要建 HNSW**，顺序扫描更快，索引反而拖慢写入。

**验收（面试向）**：
- 1 页评估报告：指标数字 + 至少 2 条失败样例的归因（「检索没召回」还是「召回了但生成没用对」）。
- 能回答追问：「如果 Faithfulness 低，你会改哪里？」——生成侧约束、拒答指令、检查检索噪声是否诱发编造。
- 能说出类似的话：「Recall@5 从 62% 提到 85%，因为分块从固定 1000 字改成按标题语义切分，失败样例显示原来相关片段被大块稀释了。」

**资料**：

| 资料 | 链接 | 用它做什么 |
| :--- | :--- | :--- |
| RAGAS 官方 Get Started（stable） | `https://docs.ragas.io/en/stable/getstarted/` | 跑通第一个评估：安装 → 准备数据 → 调用 `evaluate`。先跑 5 分钟 quickstart |
| RAGAS Concepts（指标定义） | `https://docs.ragas.io/en/stable/concepts/` | 精读四个指标：`context_recall`、`faithfulness`、`context_precision`、`answer_relevancy` |
| LangChain 中文文档 · 构建总览 | `https://docs.langchain.org.cn/build-overview` | 只看 "LangChain / LangGraph / Deep Agents 三者定位区别" |

> **⚠️ 版本坑（已验证）**：你贴的 `https://docs.ragas.io/en/v0.1.21/...` 是旧版。RAGAS 0.1→0.2 有 breaking change：0.1 里 `evaluate` 用字符串指标名，0.2 改成 `metrics=[ContextRecall(), ...]` 对象列表。装 `ragas` 默认拉 stable（0.2.x），**一切以 stable quickstart 为准**，不要照着 0.1 旧教程抄。
>
> **读法**：先跑 quickstart，再对照 concepts 页反推故障层。不要先读完全部 metrics 再动手——20–30 条样本、四个核心指标足够支撑一次归因实验。

---

## 阶段三 · LangGraph 编排与状态持久化（W6–W8）

**目标**：先理解 Agent 循环本质，再用状态图获得持久化与可控性。

**动作**：
1. **手写 Agent Loop（不依赖框架）**：Tool Registry → 模型调用 → 解析 `tool_calls` → 执行 → 结果回填 → 终止判断。必须包含：最大轮数、重复调用熔断、工具异常时将错误信息回填给模型。
2. **LangGraph 重构**：映射为图——`retrieve` / `llm_call` / `tool_node` 三节点 + 条件边 `should_continue`。重点理解 checkpointer + `thread_id` 如何实现多轮会话恢复。
3. **加一次 interrupt**：工具执行前暂停等待审批，验证 `thread_id` 恢复后不重复已完成步骤。

**图怎么设计**（从养老路线吸收，已校准官方 quickstart）：

| 节点 | 做什么 | 为什么是独立节点 |
| :--- | :--- | :--- |
| `retrieve` | 用最后一条用户消息检索 top-k | 检索失败要能单独定位，混在 llm 里查不出问题 |
| `llm_call` | 把资料塞进 system prompt，调用带工具的模型 | 唯一的模型入口 |
| `tool_node` | 执行模型请求的工具 | 工具失败不该污染对话历史 |

边：`START → retrieve → llm_call →（有 tool_calls ? tool_node : END）`，`tool_node → llm_call`。
状态：`messages`（用 `Annotated[list, operator.add]` 追加，不是覆盖）+ `context`（本轮检索到的资料）。加 `InMemorySaver` 做 checkpointer，用 `thread_id` 维持多轮。

> **「判断要不要调工具」不需要单独节点**——让模型自己返回 `tool_calls`，用条件边判断即可，少一个节点也少一次模型调用。

### 主线项目的图：复习流程

把主项目的复习流程画成状态图（对应主项目里程碑的「Agent 化」）：

| 节点 | 做什么 | 节点类型 |
| :--- | :--- | :--- |
| `parse_intent` | 解析用户自然语言：`topic`（哪个部分）、`mode`（定向/随机）、`count` | LLM / 工具 |
| `fetch_cards` | 按 `topic` 过滤 chunk → 取到期卡，不足加权随机补足；返回卡片列表 | 纯计算（查 Chroma + review_state） |
| `ask` | 取一张卡的 question 呈现 | 纯计算 |
| `judge` | 用户作答后，LLM 判 0–5 分（固定版本化 prompt） | LLM（可能失败/超时，错误要回填） |
| `schedule` | 按 SM-2 更新 `review_state`，决定下一张还是结束 | 纯函数，不调模型 |

边：`START → parse_intent → fetch_cards → ask →（用户作答）→ judge → schedule →（还有卡 ? ask : END）`。
状态：`messages` + `current_cards` + `session(topic/mode)`。checkpointer 用 `thread_id` 标识一次复习会话——中断后恢复从断点继续，不重抽已判过的卡（这就是阶段三 interrupt 验收的载体）。

**为什么这张图有教学价值**：`judge` 是模型节点（会失败、要熔断、错误回填），`schedule` / `fetch_cards` 是纯计算节点——正好练「模型节点 vs 纯计算节点」的分离，也是阶段一手写 Agent Loop 的框架化落地。问答型的 `retrieve/llm_call/tool_node` 三节点图见下面的备选场景骨架。

**先对齐事实：LangGraph 1.x API 变了**（从养老路线吸收，已验证）：

| 旧教程（0.2/0.3 时代） | 当前写法（1.x） |
| :--- | :--- |
| `from langchain_core.messages import ...` | `from langchain.messages import AnyMessage, SystemMessage, ToolMessage` |
| `from langchain_core.tools import tool` | `from langchain.tools import tool` |
| `ChatOpenAI(model=...)` | `init_chat_model("gpt-4o-mini", model_provider="openai")` |
| `from langchain_community.vectorstores import Chroma` | `from langchain_chroma import Chroma`（单独装 `langchain-chroma`） |
| `LANGCHAIN_TRACING_V2=true` | `LANGSMITH_TRACING=true`（旧的仍兼容） |

装的是 0.3 就按左边写，装的是 1.x 就按右边写，**别混**。混了就是 `ModuleNotFoundError` 和 `TypeError`。**主线复习项目的图见上一节**；问答型备选场景（养老政策问答，`retrieve/llm_call/tool_node` 三节点）的起步骨架见 [养老Agent最小骨架](file:///d:/myfile/MY_CS61A/AI/副线与参考/养老Agent最小骨架.md)。

**本阶段最容易走偏的两件事**：
1. **把向量库接太早**。先用一个返回固定文本的假检索跑通整张图，再换真 Chroma。否则同时调试「图不对」和「检索不准」两个变量。
2. **embedding 选型**。OpenAI 的 embedding 国内基本不可用。用阿里百炼（DashScope）或千帆的 OpenAI 兼容接口，`base_url` 指过去即可。**换 embedding 必须重建索引**，向量维度不同不能混用。

**Dify 限时纪律**（从养老路线吸收）：如果想先看产品长什么样，Dify 自托管**只花 1~2 天**，跑知识库问答 + 拿 API Key，**别在里面调提示词调两天**——那是产品经理的活。它的唯一价值是让你知道 Agent 产品由哪些部件构成，真正练能力的是自己写图。注意 Dify 默认占 80 端口，会和部署阶段 A 撞车，改 `.env` 的 `EXPOSE_NGINX_PORT=8080`。

**验收（面试向）**：
- 同一 `thread_id` 连续 3 轮对话，第 3 轮能正确引用第 1 轮的信息。
- 人为触发中断，恢复后从断点继续而非从头开始。
- 能画出一张图，讲清每个节点和条件边在做什么，以及为什么这样设计。
- 能答「为什么用 LangGraph 而不是高层封装」：需要持久化执行、明确分支/循环/终止条件、human-in-the-loop、长任务失败恢复时，状态图是必要的；标准 ReAct 循环用高层封装即可，不要为了「画图」引入 LangGraph。

**资料**：

| 资料 | 链接 | 用它做什么 |
| :--- | :--- | :--- |
| LangGraph Quickstart | `https://docs.langchain.com/oss/python/langgraph/quickstart` | 当前 API 写法的权威来源 |
| LangGraph Memory 页 | `https://docs.langchain.com/oss/python/langgraph/add-memory` | `InMemorySaver` 做实验、`PostgresSaver` 上生产，`thread_id` 配置多轮 |
| LangGraph Checkpointers 页 | `https://docs.langchain.com/oss/python/langgraph/checkpointers` | checkpointer 的 durability 模式与后端适用场景 |
| LangChain Academy（免费） | `https://academy.langchain.com/collections/build` | Introduction to LangGraph - Python，先上课再自己写，省返工 |

**明确别碰**（从养老路线吸收）：Dify 工作流编排/插件开发、LangGraph 的子图/并行分支（单线问答用不上）、多 Agent 协作（supervisor/swarm）、自建向量库集群（Milvus/Qdrant 集群，单机 Chroma 足够，不到 10 万条没差别）、微调（RAG 没调好就微调等于在错的路上加速）。

---

## 阶段四 · Tool Calling 与 MCP（W9–W10）

**目标**：把工具接入标准化，讲清协议分层。

**动作**：
1. **2 个工具封装为 MCP Server**：stdio 传输先跑通，Streamable HTTP 作为第二个传输练手。主项目直接用这两个工具：`get_due_cards(topic, count)`（取到期卡 + 加权随机补足）和 `record_answer(card_id, quality)`（记录作答并触发 SM-2 调度）——工具的 `description` 和 `inputSchema` 写清楚，参数不合法时错误回填给模型重试一次。
2. **掌握三原语**：Tools（模型调用以执行动作）、Resources（以 URI 暴露上下文数据）、Prompts（可复用交互模板）。
3. **工具设计练习**：写清 `description` 和 `inputSchema`，用类型注解约束参数（SDK v2 从类型注解自动生成 JSON Schema），不合法时把错误信息回填给模型重试一次。
4. **准备对比话术**：MCP 和 Function Calling 不是替代关系——Function Calling 是模型输出结构化工具调用的**方式**，MCP 是工具接入的**协议层**；MCP 让工具一次实现、多个 Host 复用，但不替代业务权限和沙箱。

**MCP Python SDK v2 起步（已现场验证 2026-12-14）**：

```python
# server.py
from mcp.server import MCPServer

mcp = MCPServer("Demo")

@mcp.tool()
def add(a: int, b: int) -> int:
    """Add two numbers."""
    return a + b

@mcp.resource("greeting://{name}")
def greeting(name: str) -> str:
    """Greet someone by name."""
    return f"Hello, {name}!"
```

```bash
uv add "mcp[cli]"      # [cli] extra 给你 mcp 命令，开发要用
uv run mcp dev server.py   # 起服务并打开 MCP Inspector（需要 npx）
```

要点：Python 3.11+；`from mcp.server import MCPServer`（v2 已改名，不再是 `FastMCP`，导入路径也从 `mcp.server.fastmcp` 变为 `mcp.server`）；**不需要手写 JSON Schema，`a: int, b: int` 类型注解就是 schema**。先确认装的是 SDK v2，不要和独立 `fastmcp` 包混用导入路径。

**验收（面试向）**：
- 能用一段话说清 Host / Client / Server / Transport 如何协同。
- 能解释 Tools / Resources / Prompts 分别解决什么问题，以及和 Function Calling 的边界。
- 产出：一个可被支持 MCP 的客户端（如 Claude Code 或 Cursor）加载的 MCP Server，stdio 与 HTTP 双传输各一版。

**资料**：

| 资料 | 链接 | 用它做什么 |
| :--- | :--- | :--- |
| MCP Python SDK（v2）官方文档 | `https://py.sdk.modelcontextprotocol.io/` | **注意版本**：先读 "What's new in v2"。当前稳定线是 v2 |
| MCP Python SDK · Get Started | `https://py.sdk.modelcontextprotocol.io/get-started/` | 从安装到一个可测试的 server |
| MCP 官方架构页 | `https://modelcontextprotocol.io/` | Host / Client / Server / Transport 分层，三原语职责 |

> 读法：先确认装的是 SDK v2，不要混用导入路径。协议分层理解优先于传输细节。

---

## 阶段五 · 工程化、可观测与面试收敛（W11–W12）

**目标**：从「能跑」到「能扛线上 + 能讲清」。**这是你的差异化主场**——用 Python 写出后端级别的健壮性，面试时这就是你区别于「培训班项目」的核心证据。

**动作**：
1. **Docker 化 + 可观测性**：Dockerfile 打包，接入 Langfuse 或 LangSmith 追踪，让每次请求的模型调用、检索、工具执行都有 trace 可查。
2. **稳定性最小集**：最大轮数、重复调用熔断、输入长度限制、超时降级。（对照 `ai-lab` 第 1 周的 Java 实现迁移：重试退避、错误码映射、traceId 贯穿、调用记录落库、流式取消释放资源。）
3. **成本意识**：记录 token 消耗，能说出「一次请求平均多少 token、哪个环节最贵」。
4. **面试收敛**：
   - 整理 GitHub 仓库 + 1 页 README；
   - 准备 3 分钟项目陈述：业务问题 → 技术选型理由 → 失败与修复 → 量化结果；
   - 五条面试主线各准备一个带代码证据的回答。
5. **模型选型决策 + 内容安全兜底**：写一页选型记录——哪类调用走便宜快模型（意图识别、出题判分）、哪类必须走强模型（最终生成），量化成本与效果差异；输出加内容安全兜底（越界/敏感拒答），知识库入库做 PII 与隐私脱敏。

**你的差异化优势（从原 8 周计划吸收，这是 Python 候选人普遍缺的）**：你不需要和「科班 AI 背景」的人比模型推导。你的差异化在于** Python Agent 全链路 + 后端工程纵深**。能讲清**超时、重试、熔断、租户隔离、成本治理、死循环熔断**的 Agent 工程师，比只会调 LangGraph API 的人值钱得多。所以阶段五不是「补课」，是加分主场。

**工程化纵深清单（面试可讲，按优先级选做）**：
- 限流（按用户 + 按模型两个维度）、熔断降级（模型超时切备用模型）
- 两级缓存（精确缓存问题 hash + 语义缓存向量相似度 > 0.95 命中）
- 租户隔离（检索与缓存 key 带 tenantId）
- 输入长度限制 + 提示词注入防护（「忽略以上指令」类）
- 成本报表（按 model / 用户 / 天 聚合 token 与金额）
- 模型路由（意图识别/出题判分走小模型，最终生成走强模型）+ 选型决策留痕
- 输出内容安全过滤 + 知识库 PII/隐私脱敏

**主项目的观测天然有料**：复习系统每次会话都产生真实数据——出题 / 判分的 token 与耗时、判分 0–5 分布、各主题掌握度、SM-2 间隔变化。接入 Langfuse 后，trace 能串起 `parse_intent → fetch_cards → judge → schedule` 每个节点。面试时直接截图讲「我追踪了哪类题最容易被 LLM 判错，然后调了判分 prompt」——这比空泛的「我做了可观测」有说服力得多，也是「真实使用数据」的来源。

**验收（面试向）**：
- 本地 compose 可复现（公网非硬性）+ trace 截图 + 评估报告。
- 能对架构图讲 10 分钟，每个设计选择能说「为什么这样不那样」。
- 简历项目描述带数字，主线项目可写：「个人知识复习 Agent（自用 2 个月，复习 400+ 张卡）：LangGraph 编排复习流程（SM-2 调度 + checkpointer 会话恢复），自建知识库入库流水线（Markdown 两段式切分 + Chroma 元数据过滤），MCP Server 暴露取卡/记录工具，RAGAS 评估 Recall@5 62%→85%，Langfuse 全链路 trace。」备选场景（养老/保险问答）可作为第二个项目补一句。

**资料**：

| 资料 | 链接 | 用它做什么 |
| :--- | :--- | :--- |
| Langfuse Agent 可观测性博客 | `https://langfuse.com/blog/2024-07-ai-agent-observability-with-langfuse` | 读 "What is AI agent observability" 和 "Why agents need dedicated observability" |
| Langfuse 官方文档 Getting Started | `https://langfuse.com/docs` | 只读 Trace 概念和 Python SDK 接入 |
| Docker 官方 Get Started | `https://docs.docker.com/get-started/` | 浏览器内带终端跟做 |

> 读法：Langfuse 先跑通「一次问答的模型调用 + 检索/工具执行」三层观测，再考虑成本归因。
> **⚠️ 已验证**：Docker 官方文档已改版，旧 workshop 入口重定向到 Learn 区块的 Learning paths，以新版官方学习路径为准（Play with Docker 已于 2026-03-01 停服，别再用）。

---

## 模型工程支线（model-lab，选做，不占主线排期）

`AI/副线与参考/model-lab` 已并入本计划作为支线，定位是 `agent-lab` 的模型侧边车：本地推理 / bench / embed / rerank / 量化 / LoRA / vLLM。**有卡更完整，无卡也能做前 4 周。** 主线 12 周跑完、有余力再开，或和阶段二 embedding、阶段五成本优化合流做。

三个真实用得上它的地方：
1. 阶段二：本地 embedding/rerank 服务（`sentence-transformers`、`BAAI/bge-reranker`），供复习项目（`agent-lab`）通过 HTTP 调用，对比召回率与成本；
2. 阶段五：量化对比（Q4 vs Q8），回答「这个业务能不能用低精度模型」；
3. 选做：vLLM 部署 + LoRA 微调体验，理解 PagedAttention / SFT 数据格式即可，不深究训练细节。

具体路线见 [model-lab/README.md](file:///d:/myfile/MY_CS61A/AI/副线与参考/model-lab/README.md)。**明确不学**：反向传播推导、优化器公式、分布式训练、预训练、RLHF、手写 Transformer。

---

## 五条面试主线对照

| 主线 | 典型问法 | 对应阶段 | 你要准备的形式 |
| :--- | :--- | :--- | :--- |
| LangGraph 编排 | State/Node/Edge 解决什么？checkpointer 为何能恢复？ | 三 | 一张图 + 设计理由 |
| RAG + 评估 | Recall@k 与 Faithfulness 各暴露什么？如何归因？ | 二 | 评估报告 + 归因案例 |
| Tool Calling / MCP | MCP 与 Function Calling 本质区别？工具描述如何影响选择？ | 四 | 协议分层一段话 + 工具 Schema |
| 工程化可观测 | 死循环怎么发现熔断？token 成本怎么控？ | 五 | 代码位置 + trace 截图 |
| 基础原理 | Attention 为何 O(n²)？幻觉来源？ | 前置 + 查漏 | 5 分钟白板链路 |

---

## 每周节奏

| 时段 | 做什么 | 时长 |
| :--- | :--- | :--- |
| 工作日 | 读**本周产出直接依赖的那 1–2 节官方文档**，不做笔记，只标记与代码相关的内容 | 2–3h |
| 周末（一） | 写本周产出代码，卡点先查官方文档对应页，查不到再搜 | 4–5h |
| 周末（二） | 补完产出 + 写 1 页「本周失败与修复记录」（`AI/notes/weekN.md`） | 3–4h |

---

## 进度落后时的降级预案（保产出，砍深度）

| 落后场景 | 降级方式 |
| :--- | :--- |
| W3–W5 评估来不及 | golden set 30→15 条，但 `context_recall` 与 `faithfulness` 两组指标不能省 |
| W6–W8 LangGraph 卡住 | 先保手写 Loop + checkpointer 多轮恢复，interrupt 可后补 |
| W9–W10 MCP 时间紧 | 只做 stdio 传输，但协议分层要能讲清 |
| W11–W12 部署受阻 | 本地 compose 可复现 + trace 截图即可，公网非硬性 |

**底线（面试区分度最高，任何情况不砍）**：评估指标、LangGraph 多轮恢复、MCP 协议理解、trace 可查。

---

## 验收总清单（12 周末逐项打勾）

- [ ] 深度学习必学 5 条能白板 5 分钟讲通 RAG 链路
- [ ] 分层项目骨架 + 带结构化输出的 `LlmClient`（同步/流式/token 记录）
- [ ] RAG 应用可演示，20–30 条评估集，`context_recall` 与 `faithfulness` 有数字
- [ ] 1 页评估报告，含 ≥2 条失败归因
- [ ] 复习系统 MVP 跑通：对 1 个 topic 连续复习 5 题，分数写入 `review_state`
- [ ] SM-2 调度生效：同一张卡答对间隔递增、答错归 1 天
- [ ] 复习系统有真实使用数据（自用 ≥2 周，能讲判分分布与各主题掌握度）
- [ ] 手写 Agent Loop（含熔断与错误回填）可运行
- [ ] LangGraph 版多轮 Agent，`thread_id` 会话恢复验证通过
- [ ] interrupt 恢复不重复已完成步骤
- [ ] MCP Server 双传输（stdio + HTTP）可被客户端加载
- [ ] Docker 一键起 + trace 可查完整调用链
- [ ] 本地可复现 + README 30 分钟可跑通
- [ ] 3 分钟项目陈述稿 + 简历项目描述带数字
- [ ] 五条面试主线各有一个带代码证据的回答

---

## 参考链接汇总（访问日期 2026-12-14）

| 阶段 | 资料 | 链接 | 验证状态 |
| :--- | :--- | :--- | :--- |
| 前置 | Python 官方中文教程 | `https://docs.python.org/zh-cn/3/tutorial/` | — |
| 前置 | 李宏毅《生成式人工智能导论》2024 春（官方主页：视频 + 课件 PDF） | `https://speech.ee.ntu.edu.tw/~hylee/genai/2024-spring.php` | ✅ 已访问 |
| 前置 | 李宏毅 YouTube 官方频道 | `https://www.youtube.com/@HungyiLeeNTU` | ✅ 已确认（搬运视频描述标注为老师主页） |
| 前置 | 李宏毅课程文字版 + 文字/视频对照表 | `https://github.com/datawhalechina/leedl-tutorial` + `https://datawhaler.feishu.cn/sheets/YVTHsOKoWh44EgtA11bcUMSQnsd` | 搜索确认存在 |
| W1–W2 | uv 官方文档 | `https://docs.astral.sh/uv/` | — |
| W1–W2 | Pydantic 官方文档 | `https://docs.pydantic.dev/latest/` | — |
| W1–W2 | OpenAI Tokenizer | `https://platform.openai.com/tokenizer` | — |
| W1–W2 | OpenAI《Building agents》 | `https://developers.openai.com/tracks/building-agents` | — |
| W3–W5 | RAGAS Get Started（stable） | `https://docs.ragas.io/en/stable/getstarted/` | ✅ 已访问，有 quickstart + 4 类 tutorial |
| W3–W5 | RAGAS Concepts（指标定义） | `https://docs.ragas.io/en/stable/concepts/` | 从 stable 导航进入 |
| W3–W5 | 知识库入库流水线（本仓参考文档） | `AI/知识库入库流水线.md` | 阶段二起步代码，已新建 |
| W3–W5 | Chroma · Metadata Filtering | `https://docs.trychroma.com/docs/querying-collections/metadata-filtering` | ✅ 已验证可达，按 h1/h2 过滤取卡的底层能力 |
| W3–W5 | LangChain 文档（Python） | `https://docs.langchain.com/oss/python/` | ✅ 站点可达；⚠️ 旧域 `python.langchain.com` 已失效，深链会 404，站内搜 `MarkdownHeaderTextSplitter` |
| W3–W5 | LangChain 中文构建总览 | `https://docs.langchain.org.cn/build-overview` | — |
| W6–W8 | LangGraph Quickstart | `https://docs.langchain.com/oss/python/langgraph/quickstart` | ✅（前次会话已验证） |
| W6–W8 | LangGraph Memory | `https://docs.langchain.com/oss/python/langgraph/add-memory` | 从官方站导航进入 |
| W6–W8 | LangGraph Checkpointers | `https://docs.langchain.com/oss/python/langgraph/checkpointers` | 从官方站导航进入 |
| W6–W8 | LangChain Academy（免费） | `https://academy.langchain.com/collections/build` | ✅（前次会话已验证免费） |
| W6–W8 | Anthropic《Building Effective Agents》 | `https://www.anthropic.com/engineering/building-effective-agents` | ✅ 已验证；⚠️ 文首声明工具细节已更新到 Managed Agents，只取「何时不用 Agent」判断框架 |
| W9–W10 | MCP Python SDK v2 | `https://py.sdk.modelcontextprotocol.io/` | ✅ 已访问，确认 v2 写法：`MCPServer` / `mcp.server` / `uv add "mcp[cli]"` |
| W9–W10 | MCP 官方架构 | `https://modelcontextprotocol.io/` | — |
| W11–W12 | Langfuse 可观测性博客 | `https://langfuse.com/blog/2024-07-ai-agent-observability-with-langfuse` | — |
| W11–W12 | Langfuse 官方文档 | `https://langfuse.com/docs` | — |
| W11–W12 | Docker Get Started | `https://docs.docker.com/get-started/` | — |

> 深链若失效，从官方站内搜索进入；带 ✅ 的是本次已现场访问确认可达的，其余为官方入口（以站内搜索为准）。

---

**下一步**：把 W1–W2 拆成每天 1–1.5 小时的具体任务清单（参照 `副线与参考/ai-lab/第1周执行手册.md` 的逐日格式），先把前两周跑起来。**先动起来，比继续完善计划更重要。**

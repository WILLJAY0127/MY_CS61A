---
title: 养老 Agent 练习路线（Dify → LangGraph → Docker）
tags:
  - 类型/方案设计
  - 领域/Agent
  - 领域/RAG
  - 场景/个人项目
  - 状态/进行中
created: 2026-12-11
updated: 2026-12-11
status: 进行中
---

# 养老 Agent 练习路线：Dify → LangGraph → Docker

> **一句话结论**：这条线值得做，但**顺序要改**——Dify 只用来「看产品长什么样」，别在里面花超过 2 天；真正练能力的是阶段 2 自己写图。另外你贴的 Dify 启动命令**少了 `cp .env.example .env`，会直接起不来**；它默认还占 80 端口，会和阶段 A 的 nginx 撞车。骨架代码见 [养老Agent最小骨架](养老Agent最小骨架.md)。

## 一、推荐顺序（6 步，已按官方现状校准）

| # | 做什么 | 判定 | 时间 | 产出 |
| --- | --- | --- | --- | --- |
| 1 | Dify 自托管，跑知识库 + 工具调用 | **必做，但限时** | 1~2 天 | 一个能对话的应用 + API Key + 部署形态 |
| 2 | LangGraph 官方课程 | **必做（新增，见下）** | 2~3 天 | 课程里的图能自己跑通 |
| 3 | 自己重写一遍 + FastAPI | **必做（主线）** | 4~7 天 | 一张状态图 + `/chat` 接口 |
| 4 | Docker 打包 | **必做** | 1~2 天 | 镜像 + compose |
| 5 | 拔高：评估 / 追踪 / 防护 | 选做，但**面试必问** | 2~3 天 | 一份带数字的评估报告 |
| 6 | LangFlow 对比 + 治理视角 | 选做 | 1 天 | 一页对比笔记 |

**时间总量**：约 2~3 周。别压缩第 3 步，它是唯一能让你在面试里讲清「Agent 内部怎么流转」的部分。

### 为什么把官方课程插到第 2 位

LangChain Academy 的 **Introduction to LangGraph** 是**免费**的（该平台的付费项只有认证考试），而且它就是官方 quickstart 的展开版。先上这门课再自己写，能省掉「凭感觉设计节点」的返工；顺序反了，你往往先写出一张错的心智模型，再用一周时间修补。

入口：https://academy.langchain.com/collections/build （Build 分类下找 Introduction to LangGraph - Python；同分类还有 Introduction to LangChain - Python）

### 为什么 LangFlow 只配 1 天

LangFlow（当前 1.13.x）和 Dify 是**同一类东西**：都是可视化编排，区别是 LangFlow 的节点更细（组件级），更接近代码结构。它的价值是「看不同编排思路」，不是「练能力」。

所以：**只做对比，不投入**。看 3 个官方模板（Agent、RAG、多工具），记下「它的节点怎么切、和 Dify 的差异」，然后回到代码。超过 1 天就是在重复已有收获。

### Microsoft Learn 的边界

它补的是「责任 AI、内容安全、生命周期治理」这类顶层概念，视角是 Azure / AI Foundry。对你的价值是**汇报和面试时能说出治理维度**；但**不能当国内合规依据**——个人信息保护、数据出境、保险行业监管要求，必须以国内法规和公司合规口径为准。挑 2~3 个模块看，别刷路径。

## 二、开跑前先说三个冲突

**1. 端口冲突（一定会踩）**

Dify 的 nginx 默认占 **80 和 443**，而你阶段 A 的 `web` 服务用的也是 80。两个一起跑，后起的那个会报 `port is already allocated`。

解法二选一：改 Dify 的 `.env`（`EXPOSE_NGINX_PORT=8080`、`EXPOSE_NGINX_SSL_PORT=8443`），或做这个练习时先 `docker compose down` 掉阶段 A。

**2. 内存冲突**

Dify 官方最低要求 **2 核 4GB**，实际跑起来是 9 个容器（api / worker / web / db / redis / weaviate / nginx / ssrf_proxy / sandbox）。Docker Desktop 还建议给到 2 vCPU + 8GB。你的机器如果同时在跑 PG + Redis + 前后端，会很卡。**做 Dify 那两天，把阶段 A 停掉。**

**3. Python 基础**

你是 Java 后端。阶段 2 卡住你的大概率不是 LangGraph，而是 Python 的**类型标注、装饰器、`dict` 当对象用、以及异步**。开跑前花半天补这四样，比边写边查省时间。

## 三、阶段 1：Dify 自托管（修正版命令）

官方文档的步骤比你贴的多两步，少任何一步都起不来：

```bash
# 1) 拉最新 release（官方推荐带 tag，避免 main 分支的不稳定改动）
git clone --branch "$(curl -s https://api.github.com/repos/langgenius/dify/releases/latest | jq -r .tag_name)" https://github.com/langgenius/dify.git

cd dify/docker

# 2) 这一步你贴的内容里没有，但不做的话 compose 缺环境变量，必失败
cp .env.example .env

# 3) 改端口，避开阶段 A 的 80
#    编辑 .env：EXPOSE_NGINX_PORT=8080、EXPOSE_NGINX_SSL_PORT=8443

docker compose up -d
docker compose ps      # 应看到 9 个容器，db/redis 为 healthy
```

访问 `http://localhost:8080/install` 初始化管理员账号（注意**不是**根路径，是 `/install`）。

> Windows + WSL2 的关键一条：源码放在 Linux 文件系统（`~/dify`），**不要放 `/mnt/d/...`**。官方文档明确建议如此，理由和 [阶段A-本机跑通](../../部署/阶段A-本机跑通.md) 里那条一样——9p 文件系统慢且事件不可靠。

**素材与配置**

1. 准备 3 类材料：长护险申报流程、居家养老评估流程、助餐助浴申请规则。**先自己读一遍并切成 500~1000 字一段**，直接扔整份 PDF 进去，召回质量会很差。
2. 建知识库 → 选默认的分段方式 → 上传 → 等索引完成
3. 新建「知识库问答」应用 → 绑定知识库 → 写提示词（明确要求「资料里没有就说不知道」）
4. 工具调用可选：加一个模拟的「查询工单状态」，只填参数说明，不用真接系统

**验收**：问「长护险怎么申请」「上门评估流程是什么」，回答里能落到具体材料；再问一个材料里没有的问题（比如「护理员月薪多少」），它应该拒答而不是编。

**拿到 API**：发布 → 访问 API → 创建 Key（`app-` 开头）。验证：

```bash
curl -X POST http://localhost:8080/v1/chat-messages \
  -H "Authorization: Bearer app-你的KEY" \
  -H "Content-Type: application/json" \
  -d '{"inputs":{},"query":"长护险怎么申请","response_mode":"blocking","user":"test-1"}'
```

**这一阶段的唯一价值**：让你知道一个 Agent 产品由哪些部件构成。**别在里面调提示词调两天**，那是产品经理的活。

## 四、阶段 2：LangGraph 代码版（主线）

### 先对齐事实：API 变了

现在官方 quickstart 的写法是：

| 旧教程（0.2/0.3 时代） | 当前写法（1.x） |
| --- | --- |
| `from langchain_core.messages import ...` | `from langchain.messages import AnyMessage, SystemMessage, ToolMessage` |
| `from langchain_core.tools import tool` | `from langchain.tools import tool` |
| `ChatOpenAI(model=...)` | `init_chat_model("gpt-4o-mini", model_provider="openai")` |
| `from langchain_community.vectorstores import Chroma` | `from langchain_chroma import Chroma`（单独装 `langchain-chroma`） |
| `LANGCHAIN_TRACING_V2=true` | `LANGSMITH_TRACING=true`（旧的仍兼容） |

装的是 0.3 就按左边写，装的是 1.x 就按右边写，**别混**。混了就是 `ModuleNotFoundError` 和 `TypeError`。

### 图怎么设计

你贴的四个节点（retrieve → judge → tool → answer）方向对，但**「判断要不要调工具」不需要单独节点**。让模型自己返回 `tool_calls`，用条件边判断有没有 `tool_calls` 即可，这是官方 quickstart 的做法，少一个节点也少一次模型调用。

| 节点 | 做什么 | 为什么是独立节点 |
| --- | --- | --- |
| `retrieve` | 用最后一条用户消息检索 top-k | 检索失败要能单独定位，混在 llm 里查不出问题 |
| `llm_call` | 把资料塞进 system prompt，调用带工具的模型 | 唯一的模型入口 |
| `tool_node` | 执行模型请求的工具 | 工具失败不该污染对话历史 |

边：`START → retrieve → llm_call →（有 tool_calls ? tool_node : END）`，`tool_node → llm_call`。

状态：`messages`（用 `Annotated[list, operator.add]` 追加，不是覆盖）+ `context`（本轮检索到的资料）。加 `InMemorySaver` 做 checkpointer，用 `thread_id` 维持多轮对话。

### 本阶段最容易走偏的两件事

1. **把向量库接太早**。先用一个返回固定文本的假检索跑通整张图，再换真 Chroma。否则你会同时调试「图不对」和「检索不准」两个变量。
2. **embedding 选型**。OpenAI 的 embedding 国内基本不可用。用阿里百炼（DashScope）或千帆的 OpenAI 兼容接口，`base_url` 指过去即可。**换 embedding 必须重建索引**，向量维度不同不能混用。

## 五、阶段 3：Docker 打包

两个方案，先做 A：

| 方案 | 组成 | 优点 | 缺点 |
| --- | --- | --- | --- |
| A 单容器 | Agent 服务 + 进程内 Chroma（`persist_directory` 挂卷） | 一条命令起，最快跑通 | 不能横向扩，索引和服务耦合 |
| B 双容器 | Agent 服务 + `chromadb/chroma` 独立容器（`HttpClient` 连） | 贴近生产，索引可单独扩 | 多一层网络配置，容易卡在连不上 |

验收不是「能起来」，是这三条：

```bash
docker compose up -d --build
curl -s localhost:8000/chat -H 'Content-Type: application/json' -d '{"message":"长护险怎么申请"}'
docker compose logs --tail=50 agent     # 能看到 retrieve / llm / tool 各步
```

## 六、阶段 4：拔高（选做，但面试必问）

| 动作 | 具体做什么 | 面试时能答什么 |
| --- | --- | --- |
| 评估链路 | 准备 30 条标准问题 + 期望要点，跑批统计命中率和拒答率 | 「我的准确率从 62% 调到 81%，靠的是重切分 + 加拒答约束」 |
| 追踪 | 开 `LANGSMITH_TRACING=true`，看每步 token 和耗时 | 「一次问答 3 次模型调用，主要耗时在 retrieve」 |
| 防护 | 输入校验、限流、提示词注入防护（如「忽略以上指令」） | 「我加了输入长度和关键词过滤，挡住了 X 类攻击」 |
| 拆分 | 把知识库同步、推理、评估拆成三个进程 | 「同步是离线任务，不该和在线推理抢资源」 |

**注意**：评估没有标准答案，但**必须有数字**。没有数字的「效果不错」在面试里等于没说。

## 七、阶段 5：换框架对比（选做）

| 框架 | 什么时候值得看 |
| --- | --- |
| LangFlow（1.13.x） | 想看「组件级」编排长什么样时。限 0.5~1 天，只产出对比笔记，别搭第二套产品 |
| OpenAI Agents SDK | 想要更轻的 handoff（转交）模型，且不介意绑 OpenAI 生态 |
| Google ADK | 主语言是 Python/Java，2025 年也出了 Go 版；你不写 Go 就没必要 |
| Microsoft Learn 的 AI 治理模块 | 只补「责任 AI、内容安全、生命周期治理」的概念；Azure 视角，不是国内合规依据 |

判断法：**你已经能用 LangGraph 讲清「图、状态、检查点」之后，再看别的框架，才看得出差异**。先看只会多一堆名词。

## 八、明确别碰

| 内容 | 为什么现在别碰 |
| --- | --- |
| Dify 的工作流编排、插件开发、私有模型接入 | 阶段 1 只需要「知识库问答 + API」，其余是产品功能，不练能力 |
| LangGraph 的 human-in-the-loop / 子图 / 并行分支 | 单线问答用不上，等你要做审批流再看 |
| 多 Agent 协作（supervisor / swarm） | 一个问题一个 Agent 都答不准，加 Agent 只会放大错误 |
| 自建向量数据库集群（Milvus/Qdrant 集群） | 单机 Chroma 足够，量级不到 10 万条没差别 |
| 微调（fine-tune） | RAG 没调好就微调，等于在错的路上加速 |

## 九、验收标准

- [ ] Dify 里能答对 3 类政策问题，且对材料外问题拒答
- [ ] 能用 curl 调通 Dify 的 `/v1/chat-messages`
- [ ] 自己写的 `/chat` 能返回答案，且日志里能看到 retrieve → llm →（tool）三步
- [ ] 多轮对话能记住上下文（同一个 `thread_id` 追问「那需要什么材料」能接上）
- [ ] 镜像 `docker compose up -d --build` 一条命令起得来
- [ ] 有 30 条问题的评估表，准确率和拒答率是数字
- [ ] 能画出一张图：用户 → FastAPI → LangGraph（3 节点）→ Chroma / 工具 → 模型

## 十、简历怎么写才有说服力

原文那句的问题是**没有一个数字**，面试官第一个问题就会问「准确率多少」，答不上来就减分。改成这样：

> 面向居家养老与长护险场景的 RAG Agent：Dify 做产品验证，LangGraph 状态图实现「检索 → 推理 → 工具调用」编排；Chroma 向量检索，FastAPI 对外提供 `/chat`；Docker Compose 一键部署。自建 30 题评估集，答案要点命中率 81%，材料外问题拒答率 93%。

数字必须是你真跑出来的。没有就先写「搭建了评估集」，别编。

## 十一、参考

- Dify 自托管（官方，含最低配置与升级步骤）：https://docs.dify.ai/en/getting-started/install-self-hosted/docker-compose
- Dify 仓库：https://github.com/langgenius/dify
- LangGraph Quickstart（当前 API 写法的权威来源）：https://docs.langchain.com/oss/python/langgraph/quickstart
- LangGraph 持久化（checkpointer）：https://docs.langchain.com/oss/python/langgraph/persistence
- LangSmith 追踪：https://docs.langchain.com/langsmith/
- LangChain 向量库集成（Chroma）：https://docs.langchain.com/oss/python/integrations/vectorstores
- LangChain Academy（课程全部免费，付费项只有认证考试）：https://academy.langchain.com/
- LangFlow 文档（当前 1.13.x）：https://docs.langflow.org/

访问日期：2026-12-11

---
title: 养老 Agent 最小骨架（LangGraph + FastAPI + Docker）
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

# 养老 Agent 最小骨架

> **一句话结论**：这个骨架只做四件事——检索、带工具的模型调用、条件边回环、HTTP 暴露。**先不接真向量库也能跑通**（`RETRIEVAL_OFF=1`），确认图对了再接 Chroma。代码按 LangChain 1.x 写；装的是 0.3 见第五节「版本不匹配」。路线与甄选见 [养老Agent练习路线](养老Agent练习路线.md)。

## 一、依赖与目录

```
agent-demo/
├── requirements.txt
├── .env.example
├── docker-compose.yml
├── Dockerfile
├── rag.py          # 向量库 + 检索
├── graph.py        # 状态图
├── app.py          # FastAPI
└── docs/           # 放 .txt / .md 材料
```

`requirements.txt`（先不锁版本，跑通后 `pip freeze > requirements.lock`）：

```text
langgraph
langchain
langchain-openai
langchain-chroma
langchain-text-splitters
chromadb
fastapi
uvicorn[standard]
```

> 有 PDF 材料再装 `pypdf`。塞整份 PDF 效果很差，先自己读一遍切成 500~1000 字的文本再入库。

`.env.example`：

```ini
OPENAI_API_KEY=sk-xxx
OPENAI_BASE_URL=https://dashscope.aliyuncs.com/compatible-mode/v1
MODEL_ID=qwen-plus
EMBEDDING_MODEL=text-embedding-v3
CHROMA_DIR=./chroma
# RETRIEVAL_OFF=1     # 接真向量库之前，先用这个跑通图
```

## 二、rag.py：检索

```python
import os
import sys
import pathlib
from functools import lru_cache

from langchain_chroma import Chroma
from langchain_openai import OpenAIEmbeddings
from langchain_text_splitters import RecursiveCharacterTextSplitter


def get_embeddings():
    # 任何 OpenAI 兼容的 embedding 服务都能用（DashScope / 千帆 / 本地 vLLM）
    # check_embedding_ctx_length=False：非 OpenAI 服务不理解 cl100k 分词，关掉更稳
    return OpenAIEmbeddings(
        model=os.getenv("EMBEDDING_MODEL", "text-embedding-v3"),
        base_url=os.getenv("OPENAI_BASE_URL"),
        api_key=os.getenv("OPENAI_API_KEY"),
        check_embedding_ctx_length=False,
    )


@lru_cache(maxsize=1)
def get_vectorstore() -> Chroma:
    # lru_cache 当单例用：每次请求都 new 一个 Chroma 会反复打开 sqlite，很慢
    return Chroma(
        persist_directory=os.getenv("CHROMA_DIR", "./chroma"),
        embedding_function=get_embeddings(),
    )


def retrieve_docs(query: str, k: int = 4) -> list[str]:
    if os.getenv("RETRIEVAL_OFF") == "1":
        # 调试图结构时用：不碰向量库，先确认节点和边是对的
        return ["（检索已关闭，仅用于验证图结构）"]

    docs = get_vectorstore().similarity_search(query, k=k)
    return [d.page_content for d in docs]


def ingest(files: list[str]) -> int:
    splitter = RecursiveCharacterTextSplitter(
        chunk_size=800, chunk_overlap=100,
        separators=["\n\n", "\n", "。", "；", " "],
    )
    texts, metas = [], []
    for f in files:
        raw = pathlib.Path(f).read_text(encoding="utf-8")
        for i, chunk in enumerate(splitter.split_text(raw)):
            texts.append(chunk)
            metas.append({"source": f, "chunk": i})

    get_vectorstore().add_texts(texts, metadatas=metas)
    return len(texts)


if __name__ == "__main__":
    root = pathlib.Path(sys.argv[1] if len(sys.argv) > 1 else "docs")
    files = [str(p) for p in root.rglob("*") if p.suffix in {".txt", ".md"}]
    print(f"写入 {ingest(files)} 个片段")
```

**一句话**：`ingest` 只做「切 + 存」，`retrieve_docs` 只做「查」。两个方向分开，换切分策略时不用动图。

## 三、graph.py：状态图

```python
import operator
from typing import Annotated, Literal, TypedDict

from langchain.chat_models import init_chat_model
from langchain.messages import AnyMessage, SystemMessage, ToolMessage
from langchain.tools import tool
from langgraph.checkpoint.memory import InMemorySaver
from langgraph.graph import END, START, StateGraph

from rag import retrieve_docs

# ---------- 工具 ----------
_FAKE_ORDERS = {
    "GD2026001": "已派单，护理员 王阿姨，预计 12-13 09:00 上门",
    "GD2026002": "评估中，等待社区卫生服务中心出结论",
}


@tool
def get_care_order_status(order_no: str) -> str:
    """查询居家养老服务工单状态。order_no 是工单号，例如 GD2026001。"""
    return _FAKE_ORDERS.get(order_no, f"未找到工单 {order_no}，请确认工单号或联系街道受理窗口")


tools = [get_care_order_status]
tools_by_name = {t.name: t for t in tools}

# ---------- 状态 ----------
class AgentState(TypedDict):
    messages: Annotated[list[AnyMessage], operator.add]  # 追加，不覆盖
    context: str                                           # 本轮检索到的资料


# ---------- 节点 ----------
SYSTEM_PROMPT = """你是居家社区养老与长护险政策助手。
规则：
1. 只依据 <资料> 里的内容回答，资料里没有就说「资料中没有相关规定，建议咨询街道受理窗口」。
2. 不要编造政策条款、补贴金额、办理时限。
3. 需要查工单时调用工具，不要猜工单状态。
"""


def retrieve(state: AgentState):
    query = state["messages"][-1].content
    docs = retrieve_docs(query, k=4)
    return {"context": "\n\n---\n\n".join(docs)}


def llm_call(state: AgentState):
    system = SystemMessage(content=f"{SYSTEM_PROMPT}\n<资料>\n{state.get('context', '')}\n</资料>")
    reply = model_with_tools.invoke([system] + state["messages"])
    return {"messages": [reply]}


def tool_node(state: AgentState):
    out = []
    for call in state["messages"][-1].tool_calls:
        observation = tools_by_name[call["name"]].invoke(call["args"])
        out.append(ToolMessage(content=str(observation), tool_call_id=call["id"]))
    return {"messages": out}


def should_continue(state: AgentState) -> Literal["tool_node", END]:
    # 模型自己决定要不要调工具，不需要单独一个「judge」节点
    return "tool_node" if state["messages"][-1].tool_calls else END


# ---------- 组装 ----------
model_with_tools = init_chat_model(
    model=__import__("os").getenv("MODEL_ID", "qwen-plus"),
    model_provider="openai",
    temperature=0,
).bind_tools(tools)


def build_graph():
    b = StateGraph(AgentState)
    b.add_node("retrieve", retrieve)
    b.add_node("llm_call", llm_call)
    b.add_node("tool_node", tool_node)

    b.add_edge(START, "retrieve")
    b.add_edge("retrieve", "llm_call")
    b.add_conditional_edges("llm_call", should_continue, ["tool_node", END])
    b.add_edge("tool_node", "llm_call")   # 工具返回后再让模型总结

    return b.compile(checkpointer=InMemorySaver())
```

**三个设计说明**：

1. `tool_node → llm_call` 回到模型，而不是直接结束。工具返回的是原始数据，得让模型转成人话。
2. 回环时**不会重新检索**（`retrieve` 只在入口跑一次）。单轮问答这样够了；要做「追问换话题」的检索，见第九节。
3. `InMemorySaver` 只活在进程内存里，重启丢对话。换 `SqliteSaver` 或 `PostgresSaver` 就能持久化。

## 四、app.py：HTTP 暴露

```python
import uuid

from fastapi import FastAPI
from langchain.messages import HumanMessage
from pydantic import BaseModel

from graph import build_graph

app = FastAPI(title="养老政策问答 Agent")
graph = build_graph()


class ChatIn(BaseModel):
    message: str
    thread_id: str | None = None


@app.get("/health")
def health():
    return {"status": "ok"}


@app.post("/chat")
def chat(body: ChatIn):
    thread_id = body.thread_id or str(uuid.uuid4())
    cfg = {"configurable": {"thread_id": thread_id}}
    out = graph.invoke({"messages": [HumanMessage(content=body.message)]}, cfg)
    return {"answer": out["messages"][-1].content, "thread_id": thread_id}
```

`thread_id` 就是会话 ID。前端把它存下来，下一轮带回来，就能接着上一轮说。

## 五、Dockerfile 与 compose

```dockerfile
FROM python:3.12-slim

WORKDIR /app
ENV PYTHONUNBUFFERED=1

COPY requirements.txt .
RUN pip install --no-cache-dir -r requirements.txt

COPY . .

EXPOSE 8000
CMD ["uvicorn", "app:app", "--host", "0.0.0.0", "--port", "8000"]
```

```yaml
services:
  agent:
    build: .
    ports:
      - "8000:8000"
    env_file: .env
    volumes:
      - ./chroma:/app/chroma     # 索引持久化，容器删了不用重建
      - ./docs:/app/docs
```

```bash
docker compose up -d --build
curl -s localhost:8000/health
curl -s localhost:8000/chat -H 'Content-Type: application/json' \
  -d '{"message":"长护险怎么申请"}'
```

## 六、第一次跑起来（四条命令）

```bash
python -m venv .venv
# Windows: .venv\Scripts\activate    Linux/WSL: source .venv/bin/activate
pip install -r requirements.txt
cp .env.example .env          # 填 key 和 base_url

RETRIEVAL_OFF=1 python -c "from graph import build_graph; \
print(build_graph().invoke({'messages':[__import__('langchain.messages',fromlist=['x']).HumanMessage(content='你好')]}))"
```

先用 `RETRIEVAL_OFF=1` 验证图能跑（会报 `context` 是假的，正常），再接索引：

```bash
python rag.py ./docs          # 建索引
uvicorn app:app --reload      # 起服务
```

## 七、五个必然会踩的坑

| 现象 | 原因 | 修法 |
| --- | --- | --- |
| `ModuleNotFoundError: langchain.messages` | 装的是 0.3 | 换成 `langchain_core.messages` / `langchain_core.tools`，或升级到 1.x |
| `InvalidDimensionException` | 换了 embedding 模型，维度变了 | **删掉 `./chroma` 重建索引**，向量维度不能混 |
| `404 Not Found` 调模型 | `OPENAI_BASE_URL` 少了 `/v1` | 兼容接口一般以 `/v1` 结尾 |
| 工具调了但回答没变 | `tool_node` 没回到 `llm_call` | 必须加 `add_edge("tool_node", "llm_call")` |
| 第二轮忘了上一轮 | 每次都用新 `thread_id` | 前端保存并回传 `thread_id` |

## 八、验收

- [ ] `RETRIEVAL_OFF=1` 时图能跑通，日志能看到 `retrieve → llm_call`
- [ ] 接上索引后，问材料内问题能答对，材料外问题会拒答
- [ ] 问「GD2026001 到哪一步了」会触发 `get_care_order_status`
- [ ] 同一个 `thread_id` 追问能接上上下文
- [ ] `docker compose up -d --build` 一条命令起得来，删容器重建索引还在

## 九、下一步改哪里（按价值排序）

1. **检索重写**：把用户口语化的问题先改写成检索友好的查询（query rewriting），准确率提升最明显
2. **重排**：检索 top-20 后用 rerank 取 top-4，比直接调 k 有效
3. **持久化 checkpointer**：换 `SqliteSaver`，重启不丢对话
4. **评估**：30 条标准问题 + 期望要点，跑批出数字（见路线的阶段 4）
5. **流式输出**：`graph.stream()` + SSE，前端体验差别很大

## 十、参考

- LangGraph Quickstart（`StateGraph` / `add_conditional_edges` / `compile` 的当前写法）：https://docs.langchain.com/oss/python/langgraph/quickstart
- LangGraph 持久化与 checkpointer：https://docs.langchain.com/oss/python/langgraph/persistence
- LangChain Chroma 集成：https://docs.langchain.com/oss/python/integrations/vectorstores
- FastAPI：https://fastapi.tiangolo.com/

访问日期：2026-12-11

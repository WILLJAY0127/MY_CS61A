# model-lab：模型工程练习场（不啃数学）

> 定位一句话：`ai-lab` 做「业务怎么用模型」，`model-lab` 做「模型怎么跑得动、跑得快、跑得便宜、按需改一点」。
> 目标不是训模型，而是能独立把现成模型部署、量化、加速、微调一点点，并用数据说明效果。

## 与 ai-lab 的分工

| | ai-lab | model-lab |
| --- | --- | --- |
| 关注点 | 意图路由、RAG、网关、评测 | 推理、量化、embedding/rerank、LoRA 微调 |
| 语言 | Java（Spring Boot） | Python（脚本 + FastAPI） |
| 产出 | 业务后端服务 | 模型侧边车服务 + 对比数据 |
| 是否必须 GPU | 不需要 | 有卡更完整，无卡也能做前四周 |

两者通过 HTTP 连接：ai-lab 调 model-lab 的 `/embed`、`/rerank`，就像调一个第三方模型服务。

## 需要多少数学

只用到下面五条，全部是「会用」而不是「会推」：

1. 向量、范数、余弦相似度（一行公式，知道越大越像即可）
2. softmax 是「把一组分数变成概率」
3. 梯度下降是「往 loss 变小的方向挪一步」
4. loss 曲线怎么读：train 降、val 不降 = 过拟合
5. 显存估算：参数量 × 每参数字节数 + KV Cache

**明确不学**：反向传播推导、优化器公式、分布式训练、预训练、RLHF、手写 Transformer。
碰到论文只看摘要、图和结论，公式跳过不影响你做事。

## 硬件自检（第一步）

```powershell
nvidia-smi
```

| 显存 | 能做什么 |
| --- | --- |
| ≥ 16G | 六周全做 |
| 8~16G | 微调用 1.5B，vLLM 用 7B 量化版 |
| 无独显 | 第 1~4 周全做（CPU 跑 0.5B/1.5B），第 5 周做数据 + few-shot 对照，第 6 周读文档画架构图 |

CPU 跑 1.5B Q4 大约 2~5 token/s，做性能对比足够，不要期待流畅对话。

## 六周路线

### 第 1 周：本地推理与 API

**目标**：把模型跑起来，并且像调千帆一样调它。

**要懂**
- GGUF 是什么，量化等级 `Q4_K_M` / `Q8_0` / `F16` 的取舍
- 模型大小与内存的关系：1.5B 参数 × 4bit ≈ 0.9G 权重，再加 KV Cache
- OpenAI 兼容接口：`/v1/chat/completions`，流式与非流式

**练习**
1. `docker compose up -d`，`docker exec -it model-lab-ollama ollama pull qwen2.5:1.5b`
2. 用 `scripts/bench_llm.py` 跑 10 次，记录 TTFT 与 tokens/s
3. 用 curl 调一次非流式、一次流式，对照第 1 周 Java 版 `LlmClient`
4. 同一模型换 `qwen2.5:1.5b-instruct-q8_0` 再测一次

**验收**
- 能说出「1.5B Q4 大约占多少内存」，并用 `docker stats` 实测对上
- 能解释为什么同一个模型不同 tag 的速度和体积不同

### 第 2 周：性能与并发

**目标**：用数据说清「快不快、能扛多少」。

**要懂**
- TTFT（首 token 延迟）与 TPOT（每 token 时间）的区别
- 吞吐与延迟是 trade-off：并发上去吞吐涨、单请求延迟也涨
- `num_ctx` 越大越吃显存；上下文长度直接影响 KV Cache

**练习**
1. `bench_llm.py --concurrency 1 / 4 / 8`，各跑 20 次，输出 P50/P95 TTFT、总吞吐
2. 对比 0.5B / 1.5B / 3B 三个模型，同一批 prompt
3. 把结果整理成一张表，画「并发 vs 吞吐」折线

**验收**
- 能指出吞吐曲线的拐点，并解释拐点由什么资源决定（CPU 核数 / 显存 / 批处理）
- 能回答「这个模型部署在 4 核 8G 上，QPS 大概多少」，并给出实测依据

### 第 3 周：embedding / rerank 服务

**目标**：把 embedding 本地化，供 ai-lab 调用。

**要懂**
- embedding 维度（bge-small-zh 是 512 维）、归一化后余弦=内积
- 批量编码的收益，以及为什么批量太大反而慢
- rerank 是 cross-encoder：更准、更慢，只用于 topK 精排

**练习**
1. 起 `scripts/embed_server.py`，测单条与 batch=32 的延迟差
2. 把 ai-lab 第 3 周的 embedding 调用切到本地服务，对比召回率与成本
3. 加一个 `/rerank` 接口（`BAAI/bge-reranker-base`），接在 ai-lab 检索后

**验收**
- ai-lab 检索改成本地 embedding 后，recall@5 有前后对比数据
- 能说清「什么时候值得加 rerank」，而不是无脑加

### 第 4 周：量化对比

**目标**：回答「这个业务能不能用低精度模型」。

**要懂**
- 量化误差来自哪里：权重精度损失、激活异常值
- Q4 与 Q8 的质量差距通常体现在长尾知识和长上下文
- 量化只省显存和带宽，不改变模型能力上限

**练习**
1. 同一模型跑 Q4 / Q8 两版，20 条业务问题抽样对比答案质量
2. 记录速度、显存、答案差异三类数据
3. 找 3 条「Q4 明显变差」的 case，分析原因

**验收**
- 能给出结论：「我们的场景用 Q4 可以/不可以」，并附三条证据

### 第 5 周：微调体验（有卡）/ 数据与对照（无卡）

**目标**：亲手做一次 SFT，并搞清楚它和 few-shot 的边界。

**要懂**
- LoRA 是在原权重旁加低秩矩阵，只训练这一小部分
- SFT 是监督微调：数据格式比数据量重要
- 微调改变「风格和格式」，很难改变「知识」

**练习（有卡）**
1. 用 `lora/data/sample.jsonl` 的格式，整理 100 条意图分类数据
2. `pip install -r lora/requirements.txt`，跑 `python lora/train_qlora.py`
3. 观察 loss 曲线，用训练后的模型跑 10 条测试问题，统计准确率

**练习（无卡）**
1. 同样整理 100 条数据
2. 用千帆/API 模型做 zero-shot 与 few-shot 对照，统计准确率
3. 把「微调 vs few-shot」的成本、迭代速度、准确率列成表

**验收**
- 能说清你的场景该选微调还是 few-shot，理由带数据
- 能解释 loss 曲线哪一段是过拟合

### 第 6 周：推理引擎与收尾

**目标**：知道 vLLM 这类引擎解决了什么，能量化差距。

**要懂**
- PagedAttention 解决 KV Cache 显存碎片
- continuous batching 让新请求不用等整批结束
- `max_num_seqs`、`gpu_memory_utilization` 两个关键参数

**练习（有卡）**
1. vLLM 部署同一模型，用同一个 bench 脚本对比 ollama
2. 调 `max_num_seqs` 从 8 到 64，观察吞吐与 P99

**练习（无卡）**
1. 读 vLLM 文档的 PagedAttention 一节
2. 画一张「请求 → 调度 → KV Cache 分页」的图，能讲 5 分钟

**验收**
- 能量化说出「换 vLLM 提升多少」，或说清「当前量级为什么不需要」
- 产出一页对比报告：模型、精度、硬件、吞吐、延迟、成本

## 目录说明

```
model-lab/
├── README.md                  # 本文件：路线与验收
├── docker-compose.yml         # ollama（本地模型运行时）
├── requirements.txt           # 第 1~4 周依赖
├── scripts/
│   ├── bench_llm.py           # 压测：TTFT、吞吐、并发
│   └── embed_server.py        # embedding HTTP 服务
└── lora/
    ├── requirements.txt       # 第 5 周依赖（需 GPU）
    ├── train_qlora.py         # 最小 QLoRA 脚本
    └── data/sample.jsonl      # 20 条意图分类示例
```

## 起步命令

```powershell
cd d:\myfile\MY_CS61A\AI\model-lab
docker compose up -d
docker exec -it model-lab-ollama ollama pull qwen2.5:1.5b

python -m venv .venv
.\.venv\Scripts\Activate.ps1
pip install -r requirements.txt

python scripts/bench_llm.py --model qwen2.5:1.5b --requests 10 --concurrency 1
uvicorn scripts.embed_server:app --port 8100
```

## 避坑

1. **不要一上来装 CUDA 全家桶**。先用 ollama，跑通了再考虑 vLLM
2. **不要下 70B 模型**。1.5B 能验证的结论，70B 不会多给你
3. **不要为了微调而微调**。先做 few-shot 对照，数据不够时微调只会更差
4. **不要只贴截图**。每周都要有表：模型、精度、硬件、延迟、吞吐、准确率
5. **不要和算法岗对标**。你的目标是「能把模型用明白」，不是「能发明模型」

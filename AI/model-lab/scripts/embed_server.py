"""本地 embedding HTTP 服务，供 ai-lab 通过 HTTP 调用。

启动：
  uvicorn scripts.embed_server:app --port 8100

调用：
  POST /embed {"texts": ["保单等待期是多久"], "normalize": true}

bge 系列模型查询侧建议加指令前缀（见教程），这里保持通用接口，前缀由调用方决定。
"""

import os

from fastapi import FastAPI
from pydantic import BaseModel
from sentence_transformers import SentenceTransformer

MODEL_NAME = os.getenv("EMBED_MODEL", "BAAI/bge-small-zh-v1.5")
DEVICE = os.getenv("EMBED_DEVICE", "cpu")
BATCH_SIZE = int(os.getenv("EMBED_BATCH_SIZE", "32"))

app = FastAPI(title="model-lab embedding")
_model = None


def get_model() -> SentenceTransformer:
    # 懒加载：避免 uvicorn --reload 时重复加载占内存
    global _model
    if _model is None:
        _model = SentenceTransformer(MODEL_NAME, device=DEVICE)
    return _model


class EmbedRequest(BaseModel):
    texts: list[str]
    normalize: bool = True


@app.get("/health")
def health():
    return {"status": "ok", "model": MODEL_NAME, "device": DEVICE}


@app.post("/embed")
def embed(req: EmbedRequest):
    if not req.texts:
        return {"model": MODEL_NAME, "dim": 0, "vectors": []}
    vectors = get_model().encode(
        req.texts, normalize_embeddings=req.normalize, batch_size=BATCH_SIZE
    )
    return {
        "model": MODEL_NAME,
        "dim": int(vectors.shape[1]),
        "vectors": vectors.tolist(),
    }

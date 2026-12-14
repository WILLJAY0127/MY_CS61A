"""LLM 推理性能压测：首 token 延迟（TTFT）、总延迟、输出吞吐。

只依赖 httpx，兼容任何 OpenAI 协议的 /v1/chat/completions（ollama、vLLM、千帆）。

用法：
  python scripts/bench_llm.py --model qwen2.5:1.5b --requests 20 --concurrency 4
"""

import argparse
import asyncio
import json
import statistics
import time

import httpx

PROMPT = "用三句话解释什么是向量检索。"


async def one_request(client: httpx.AsyncClient, url: str, model: str, max_tokens: int):
    payload = {
        "model": model,
        "messages": [{"role": "user", "content": PROMPT}],
        "max_tokens": max_tokens,
        "temperature": 0.2,
        "stream": True,
    }
    start = time.perf_counter()
    ttft = None
    chars = 0
    usage_tokens = None

    async with client.stream("POST", url, json=payload) as resp:
        resp.raise_for_status()
        async for line in resp.aiter_lines():
            if not line.startswith("data:"):
                continue
            data = line[len("data:"):].strip()
            if data == "[DONE]":
                break
            chunk = json.loads(data)
            if chunk.get("usage"):
                usage_tokens = chunk["usage"].get("completion_tokens")
            choices = chunk.get("choices") or []
            if not choices:
                continue
            delta = choices[0].get("delta") or {}
            content = delta.get("content") or ""
            if content:
                if ttft is None:
                    ttft = time.perf_counter() - start
                chars += len(content)

    total = time.perf_counter() - start
    # 服务端没返回 usage 时按字符数粗估（中文约 1 字 ≈ 1 token）
    out_tokens = usage_tokens or max(1, chars)
    return (ttft if ttft is not None else total), total, out_tokens


async def worker(sem, client, url, model, max_tokens, results, errors):
    async with sem:
        try:
            results.append(await one_request(client, url, model, max_tokens))
        except Exception as exc:  # 压测里单个请求失败不应中断整体
            errors.append(repr(exc))


async def run(args):
    url = args.base_url.rstrip("/") + "/chat/completions"
    sem = asyncio.Semaphore(args.concurrency)
    results, errors = [], []

    async with httpx.AsyncClient(timeout=120.0) as client:
        start = time.perf_counter()
        await asyncio.gather(*[
            worker(sem, client, url, args.model, args.max_tokens, results, errors)
            for _ in range(args.requests)
        ])
        wall = time.perf_counter() - start

    if not results:
        print("全部请求失败，检查服务是否启动：", errors[:3])
        return

    ttfts = sorted(r[0] for r in results)
    totals = [r[1] for r in results]
    tokens = sum(r[2] for r in results)

    def pct(values, p):
        idx = min(len(values) - 1, int(round((p / 100) * (len(values) - 1))))
        return values[idx]

    print(f"模型           : {args.model}")
    print(f"并发 / 请求数  : {args.concurrency} / {args.requests}")
    print(f"成功 / 失败    : {len(results)} / {len(errors)}")
    print(f"TTFT P50 / P95 : {pct(ttfts, 50) * 1000:.0f} ms / {pct(ttfts, 95) * 1000:.0f} ms")
    print(f"总延迟 平均    : {statistics.mean(totals) * 1000:.0f} ms")
    print(f"输出 token 总数: {tokens}")
    print(f"吞吐           : {tokens / wall:.2f} tokens/s（整体）")


def main():
    parser = argparse.ArgumentParser()
    parser.add_argument("--base-url", default="http://localhost:11434/v1")
    parser.add_argument("--model", default="qwen2.5:1.5b")
    parser.add_argument("--requests", type=int, default=20)
    parser.add_argument("--concurrency", type=int, default=1)
    parser.add_argument("--max-tokens", type=int, default=128)
    args = parser.parse_args()
    asyncio.run(run(args))


if __name__ == "__main__":
    main()

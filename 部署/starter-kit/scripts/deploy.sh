#!/usr/bin/env bash
# 一键发布：构建 → 起容器 → 等健康检查 → 失败打日志
set -euo pipefail

cd "$(dirname "$0")/.."
set -a
source .env
set +a

echo "==> 构建镜像"
docker compose build --pull

echo "==> 启动容器"
docker compose up -d --remove-orphans

echo "==> 等待健康检查"
healthy=0
for _ in $(seq 1 30); do
  if curl -fsS "http://localhost:${HTTP_PORT}/api/actuator/health" >/dev/null 2>&1; then
    healthy=1
    break
  fi
  sleep 3
done

docker compose ps

if [[ "$healthy" -ne 1 ]]; then
  echo "!! 健康检查未通过，输出最近日志"
  docker compose logs --tail=100 api
  exit 1
fi

echo "发布成功"

#!/usr/bin/env bash
# 从备份恢复：先停 api，再重建库，最后恢复并启动
set -euo pipefail

cd "$(dirname "$0")/.."
set -a
source .env
set +a

FILE="${1:-}"
if [[ -z "$FILE" || ! -f "$FILE" ]]; then
  echo "用法: $0 <备份文件.dump.gz>"
  exit 1
fi

read -r -p "将覆盖数据库 ${DB_NAME}，确认请输入 yes: " ans
[[ "$ans" == "yes" ]] || { echo "已取消"; exit 1; }

if [[ "$FILE" == *.gz ]]; then
  TMP="$(mktemp --suffix=.dump)"
  gunzip -c "$FILE" > "$TMP"
else
  TMP="$FILE"
fi

docker compose stop api

docker compose exec -T postgres psql -U "$DB_USER" -d postgres \
  -c "DROP DATABASE IF EXISTS \"${DB_NAME}\" WITH (FORCE);" \
  -c "CREATE DATABASE \"${DB_NAME}\" OWNER \"${DB_USER}\";"

docker compose exec -T postgres pg_restore -U "$DB_USER" -d "$DB_NAME" --no-owner < "$TMP"

docker compose start api
echo "恢复完成，检查业务数据后再观察 5 分钟日志"

#!/usr/bin/env bash
# 每日备份：建议放进 crontab，例：0 3 * * * /opt/myapp/deploy/backup_pg.sh
set -euo pipefail

cd "$(dirname "$0")/.."
set -a
source .env
set +a

BACKUP_DIR="${BACKUP_DIR:-backups}"
RETAIN_DAYS="${RETAIN_DAYS:-7}"
mkdir -p "$BACKUP_DIR"

TS=$(date +%F_%H%M%S)
FILE="$BACKUP_DIR/${DB_NAME}-${TS}.dump"

# 容器内 pg_dump 输出到宿主机文件，自定义格式支持并行恢复
docker compose exec -T postgres pg_dump -U "$DB_USER" -d "$DB_NAME" -Fc > "$FILE"
gzip -f "$FILE"

echo "备份完成: ${FILE}.gz ($(du -h "${FILE}.gz" | cut -f1))"

# 清理过期备份
find "$BACKUP_DIR" -name "*.dump.gz" -mtime +"$RETAIN_DAYS" -delete

# 异地备份（可选）：装 rclone 后取消注释
# rclone copy "${FILE}.gz" oss:my-bucket/pg-backups/

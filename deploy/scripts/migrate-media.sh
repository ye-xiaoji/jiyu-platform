#!/usr/bin/env bash
set -euo pipefail

DEPLOY_DIR="$(cd -- "$(dirname -- "${BASH_SOURCE[0]}")/.." && pwd)"
SOURCE_DIR="$DEPLOY_DIR/../app/backend/var/media"
if [[ ! -d "$SOURCE_DIR" ]]; then
  printf 'Local media directory does not exist: %s; nothing migrated.\n' "$SOURCE_DIR" >&2
  exit 1
fi
if [[ ! -f "$DEPLOY_DIR/.env" ]]; then
  printf 'Missing %s/.env; fill deployment values first.\n' "$DEPLOY_DIR" >&2
  exit 1
fi

compose=(docker compose -f "$DEPLOY_DIR/docker-compose.yml" --env-file "$DEPLOY_DIR/.env")
# 只读挂载源目录；不使用 --overwrite/--remove，避免改写已存在对象或删除远端文件。
"${compose[@]}" run --rm --no-deps -T --entrypoint /bin/sh \
  -v "$SOURCE_DIR:/source:ro" minio-init -ec \
  'mc alias set storage http://minio:9000 "$MINIO_ROOT_USER" "$MINIO_ROOT_PASSWORD"; mc mb --ignore-existing "storage/$MINIO_BUCKET"; mc mirror --exclude ".upload-*" /source "storage/$MINIO_BUCKET"'
printf 'Local media migration completed.\n'

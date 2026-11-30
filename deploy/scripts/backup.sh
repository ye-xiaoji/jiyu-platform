#!/usr/bin/env bash
set -euo pipefail
umask 077

DEPLOY_DIR="$(cd -- "$(dirname -- "${BASH_SOURCE[0]}")/.." && pwd)"
if [[ ! -f "$DEPLOY_DIR/.env" ]]; then
  printf 'Missing %s/.env\n' "$DEPLOY_DIR" >&2
  exit 1
fi

compose=(docker compose -f "$DEPLOY_DIR/docker-compose.yml" --env-file "$DEPLOY_DIR/.env")
BACKUP_DIR="$DEPLOY_DIR/backups/$(date -u +%Y%m%dT%H%M%SZ)-$$"
mkdir -p "$BACKUP_DIR/minio"
"${compose[@]}" exec -T postgres sh -ec \
  'PGPASSWORD="$POSTGRES_PASSWORD" pg_dump -U "$POSTGRES_USER" -d "$POSTGRES_DB" -Fc' \
  > "$BACKUP_DIR/postgres.dump.partial"
mv -- "$BACKUP_DIR/postgres.dump.partial" "$BACKUP_DIR/postgres.dump"

"${compose[@]}" run --rm --no-deps -T --entrypoint /bin/sh \
  -v "$BACKUP_DIR/minio:/backup" minio-init -ec \
  'mc alias set storage http://minio:9000 "$MINIO_ROOT_USER" "$MINIO_ROOT_PASSWORD"; mc mirror "storage/$MINIO_BUCKET" /backup'
# D1 仍有本地媒体卷；同时归档，避免只备份尚未接入的 MinIO。
"${compose[@]}" exec -T java tar -C /app/backend/var/media -cf - . \
  > "$BACKUP_DIR/local-media.tar.partial"
mv -- "$BACKUP_DIR/local-media.tar.partial" "$BACKUP_DIR/local-media.tar"
printf 'Backup completed: %s\n' "$BACKUP_DIR"

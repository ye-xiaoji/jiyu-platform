#!/usr/bin/env bash
set -euo pipefail

DEPLOY_DIR="$(cd -- "$(dirname -- "${BASH_SOURCE[0]}")/.." && pwd)"
if [[ ! -f "$DEPLOY_DIR/.env" ]]; then
  printf 'Missing %s/.env; copy .env.example and fill deployment values first.\n' "$DEPLOY_DIR" >&2
  exit 1
fi

docker compose -f "$DEPLOY_DIR/docker-compose.yml" --env-file "$DEPLOY_DIR/.env" config --quiet
docker compose -f "$DEPLOY_DIR/docker-compose.yml" --env-file "$DEPLOY_DIR/.env" up -d --build

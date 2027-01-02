#!/usr/bin/env bash
set -euo pipefail

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
ROOT="$(dirname "$SCRIPT_DIR")"
VPS_HOST="${VPS_HOST:-smort.felixkroemer.com}"
VPS_USER="${VPS_USER:-deploy}"
REMOTE_DIR="${REMOTE_DIR:-/opt/smort}"

echo "==> Building application jar"
( cd "$ROOT" && ./mvnw -DskipTests package )

echo "==> Ensuring remote directories exist"
ssh "${VPS_USER}@${VPS_HOST}" "mkdir -p '${REMOTE_DIR}' '${REMOTE_DIR}/target'"

echo "==> Copying deployment files to ${VPS_USER}@${VPS_HOST}:${REMOTE_DIR}"
scp \
  "$ROOT/target/smort-0.0.1-SNAPSHOT.jar" \
  "${VPS_USER}@${VPS_HOST}:${REMOTE_DIR}/target/"

scp \
  "$ROOT/Dockerfile" \
  "$ROOT/docker-compose.yaml" \
  "$ROOT/Caddyfile" \
  "$ROOT/.dockerignore" \
  "${VPS_USER}@${VPS_HOST}:${REMOTE_DIR}/"

echo "==> Starting stack"
ssh "${VPS_USER}@${VPS_HOST}" \
  "cd '${REMOTE_DIR}' && docker compose up -d --build && docker compose restart caddy"

echo "==> Deploy complete"

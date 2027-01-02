# VPS Deployment Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Add a side-by-side single-VPS Docker Compose deployment of the app with Caddy and DynamoDB Local, deployed by an SSH script, without changing the existing AWS deployment.

**Architecture:** One Compose project on a Hetzner CX22 runs `caddy`, `app`, and `dynamodb-local`. Caddy is the only public service and uses its built-in automatic HTTPS; the app reaches DynamoDB Local over the Compose network using AWS SDK environment variables. A new `scripts/deploy-vps.sh` builds the jar locally, copies files over SSH, and runs Compose on the server.

**Tech Stack:** Docker Compose, Caddy 2, Amazon DynamoDB Local, Bash, existing Spring Boot/Maven build.

**Spec:** `docs/superpowers/specs/2027-01-02-vps-deployment-design.md`

## Global Constraints

- Work on feature branch `feat/vps-deploy`; never modify `main`.
- Leave `terraform/`, `scripts/deploy.sh`, and the existing AWS workflow untouched.
- One VPS: Hetzner CX22, Ubuntu 24.04, x86_64; domain `smort.felixkroemer.com`.
- Flat API paths; no `/api` prefix.
- No backups and no DynamoDB table creation/seed logic.
- No Java changes.
- Server `.env` at `/opt/smort/.env` is created/managed manually and must never be copied, overwritten, or deleted by the deploy script.
- No new automated tests (per `AGENTS.md`); do not run `./mvnw compile`, `./mvnw test`, or other Maven build commands during implementation.
- Prefer built-in Compose/Caddy/AWS SDK behavior; no extra containers, reverse-proxy plugins, registries, or provisioning automation.

## Review Focus

- Deploy script runs against a server with an existing `.env`; `.env` must remain untouched and no file deletion must occur.
- Caddyfile changes on redeploy: the new config must actually be loaded without manual intervention.
- DynamoDB Local data across app/server container restarts: `-dbPath` must point at the mounted volume.
- Public exposure: only Caddy publishes non-loopback host ports; app and DynamoDB Local must not be reachable from the internet.
- App startup with `.env` values: `BASE_DATA_DIR=/data` and SDK endpoint/credential env vars must reach the app container and match the mounted volume/service name.

---

### Task 1: Compose stack and Caddyfile

**Files:**
- Create: `docker-compose.vps.yaml`
- Create: `Caddyfile`

**Interfaces:**
- Produces: Compose services `caddy`, `app`, `dynamodb-local`; named volumes `caddy_data`, `caddy_config`, `app_data`, `ddb_data`; internal hosts `app:8080` and `dynamodb-local:8000`; `Caddyfile` site block for `smort.felixkroemer.com`.

- [ ] **Step 1: Create `docker-compose.vps.yaml`**

Create the file with contents:

```yaml
services:
  caddy:
    image: caddy:2-alpine
    ports:
      - "80:80"
      - "443:443"
      - "443:443/udp"
    volumes:
      - ./Caddyfile:/etc/caddy/Caddyfile:ro
      - caddy_data:/data
      - caddy_config:/config
    depends_on:
      - app
    restart: unless-stopped

  app:
    build: .
    env_file:
      - path: .env
        required: false
    environment:
      AWS_ENDPOINT_URL_DYNAMODB: http://dynamodb-local:8000
      AWS_ACCESS_KEY_ID: local
      AWS_SECRET_ACCESS_KEY: local
      AWS_REGION: eu-central-1
    volumes:
      - app_data:/data
    depends_on:
      - dynamodb-local
    restart: unless-stopped

  dynamodb-local:
    image: amazon/dynamodb-local
    user: root
    command: "-jar DynamoDBLocal.jar -sharedDb -dbPath /home/dynamodblocal/data"
    ports:
      - "127.0.0.1:8000:8000"
    volumes:
      - ddb_data:/home/dynamodblocal/data
    restart: unless-stopped

volumes:
  caddy_data:
  caddy_config:
  app_data:
  ddb_data:
```

- [ ] **Step 2: Create `Caddyfile`**

```caddyfile
smort.felixkroemer.com {
    reverse_proxy app:8080
}
```

- [ ] **Step 3: Verify Compose config and exposure**

Run: `docker compose -f docker-compose.vps.yaml config` (skip if Docker CLI is unavailable in this environment).
Expected: config parses successfully; only `caddy` publishes `80`, `443/tcp`, `443/udp`; `dynamodb-local` publishes only `127.0.0.1:8000`; `app` has no `ports`; volumes `caddy_data`, `caddy_config`, `app_data`, `ddb_data` exist; app environment contains the four `AWS_*` values above; `app` mounts `app_data` at `/data`; `dynamodb-local` mounts `ddb_data` at `/home/dynamodblocal/data`.

Also check `docker compose -f docker-compose.vps.yaml config` output: service `app` uses optional `.env` via long-syntax `env_file` (`path: .env`, `required: false`); `dynamodb-local` has `user: root`; no AWS secret values are hardcoded in `docker-compose.vps.yaml`.

- [ ] **Step 4: Commit**

```bash
git add docker-compose.vps.yaml Caddyfile
git commit -m "feat(deploy): add Docker Compose VPS stack with Caddy"
```

---

### Task 2: Environment example and VPS deploy script

**Files:**
- Modify: `.env.example`
- Create: `scripts/deploy-vps.sh` (executable)

**Interfaces:**
- Consumes: built jar at `target/smort-0.0.1-SNAPSHOT.jar`; files `Dockerfile`, `docker-compose.vps.yaml`, `Caddyfile`, `.dockerignore`.
- Produces: `scripts/deploy-vps.sh` with defaults `VPS_HOST=smort.felixkroemer.com`, `VPS_USER=fekr`, `REMOTE_DIR=/opt/smort`, overridable via environment variables.

- [ ] **Step 1: Fill `.env.example` with placeholder keys**

```dotenv
OPENAI_API_KEY=replace-me
OPENAI_MODEL=gpt-4o
AUTH0_CLIENT_ID=replace-me
AUTH0_ISSUER_URI=https://your-tenant.eu.auth0.com/
SMORT_ALLOWED_EMAIL=you@example.com
BASE_DATA_DIR=/data
ANALYSIS_DB_DIRECTORY_NAME=anki/db
ANALYSIS_MAX_DB_SIZE=52428800
```

- [ ] **Step 2: Create `scripts/deploy-vps.sh`**

Create the script with this behavior and content:

```bash
#!/usr/bin/env bash
set -euo pipefail

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
ROOT="$(dirname "$SCRIPT_DIR")"
VPS_HOST="${VPS_HOST:-smort.felixkroemer.com}"
VPS_USER="${VPS_USER:-fekr}"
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
  "$ROOT/docker-compose.vps.yaml" \
  "$ROOT/Caddyfile" \
  "$ROOT/.dockerignore" \
  "${VPS_USER}@${VPS_HOST}:${REMOTE_DIR}/"

echo "==> Starting stack"
ssh "${VPS_USER}@${VPS_HOST}" \
  "cd '${REMOTE_DIR}' && docker compose -f docker-compose.vps.yaml up -d --build && docker compose -f docker-compose.vps.yaml restart caddy"

echo "==> Deploy complete"
```

Make it executable: `chmod +x scripts/deploy-vps.sh`.

The script intentionally does not read, copy, or delete `.env` on the server. Use `scp` only for the listed files; do not add `--delete` or directory-wide sync.

- [ ] **Step 3: Verify script syntax and safety**

Run: `bash -n scripts/deploy-vps.sh`
Expected: exits 0 with no output.

Run: `git diff --check` and confirm `scripts/deploy-vps.sh` is executable.
Expected: no whitespace errors; script mode is executable.

Verify by reading the script that it references only `target/smort-0.0.1-SNAPSHOT.jar`, `Dockerfile`, `docker-compose.vps.yaml`, `Caddyfile`, and `.dockerignore` in `scp`, and does not touch `.env`.

- [ ] **Step 4: Commit**

```bash
git add .env.example scripts/deploy-vps.sh
git commit -m "feat(deploy): add VPS deploy script"
```

---

### Task 3: Final review and deploy readiness

**Files:**
- Verify only; no file changes expected.

- [ ] **Step 1: Review branch diff against AWS side-by-side constraint**

Run: `git diff --stat d8d1bab` and `git diff d8d1bab -- terraform scripts/deploy.sh`
Expected: `terraform/` and `scripts/deploy.sh` have no changes; only design/plan docs, `docker-compose.vps.yaml`, `Caddyfile`, `.env.example`, and `scripts/deploy-vps.sh` changed.

- [ ] **Step 2: Human deployment smoke test after VPS creation**

Not run by implementation agents. After the VPS exists with Docker/Compose, DNS pointing at it, ports 80/443 open, and `/opt/smort/.env` populated:

1. Run `./scripts/deploy-vps.sh` from the worktree on this branch.
2. On the VPS, run `docker compose ps`: all three services running; only `caddy` and loopback `dynamodb-local` ports exposed.
3. Run `curl -fsS https://smort.felixkroemer.com/actuator/health` and expect an `UP` response.
4. Run `docker compose logs dynamodb-local` and confirm there are no SQLite `unable to open database file` errors (the health check alone does not touch DynamoDB).
5. Run `docker compose restart dynamodb-local` (or restart the stack) and confirm DynamoDB Local still has its data (once any is created) and `app_data` still contains its files.

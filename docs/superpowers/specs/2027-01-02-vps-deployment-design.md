# VPS deployment design

Date: 2027-01-02
Status: proposed

## Intent and why

Add a single cheap VPS deployment option alongside the existing AWS ECS
deployment so the app can run for roughly EUR 10-15 per month on one platform,
using the same `amazon/dynamodb-local` image as the local test setup. The AWS
deployment stays in place and untouched. The VPS setup should be as simple as
possible: use Docker Compose, Caddy, and AWS SDK built-in behavior with as
little custom code or configuration as possible.

## Goals

- Add the VPS deployment side by side with the existing AWS deployment.
- Run the existing Spring Boot app, DynamoDB Local, and a TLS-terminating
  reverse proxy on one Hetzner CX22 VPS (Ubuntu 24.04, x86_64).
- Serve the API over HTTPS at `smort.felixkroemer.com` with the existing flat
  paths (no `/api` prefix), forwarded to the app on port 8080.
- Persist the DynamoDB Local data and the app's `BASE_DATA_DIR` on the VPS.
- Deploy with one script from the developer machine over SSH.
- No AWS services or AWS credentials needed at runtime.

## Non-goals

- Frontend deployment (deferred).
- Backups (explicitly excluded for now).
- Creating the `common-table` table and its GSIs on DynamoDB Local (explicitly
  excluded; the table is assumed to exist).
- Migrating existing AWS DynamoDB data.
- Changing, tearing down, or replacing the existing AWS resources, Terraform
  code, or AWS deploy script.
- High availability, zero-downtime deploys, monitoring/log shipping.
- Automatic provisioning of the VPS.

## Anti-goals

- A second VPS or a separate deployment pipeline for the frontend.
- A separate managed or hosted DynamoDB.
- Custom proxy logic, custom TLS handling, or custom Caddy modules.
- A container registry or CI pipeline when a direct SSH deploy works.

## Constraints and decisions

- One VPS: Hetzner CX22, Ubuntu 24.04, x86_64 (DynamoDB Local is safest on
  amd64). Domain: `smort.felixkroemer.com`.
- Deployment: manual script over SSH; no registry.
- Secrets/config: an untracked `.env` file on the server at `/opt/smort/.env`.
- No backups.
- Simplicity rule: prefer built-in Caddy, Docker Compose, and AWS SDK
  features over custom scripts/code.

## Approaches considered

1. **Docker Compose + Caddy on one VPS (chosen).** Three services in one
   Compose project; Caddy terminates TLS and proxies to the app. Fewest moving
   parts and meets the cost and one-platform requirements.
2. **Compose + Dokploy/Coolify.** Same containers with a UI and git deploys,
   but adds another platform component to run and maintain.
3. **Compose + Kamal.** SSH-based rolling deploys, but an extra tool and
   configuration for little benefit on a single node.

## Design

### Compose stack

One `docker-compose.vps.yaml` at the repo root with three services on the
default network. The local development compose file stays the default
`docker-compose.yaml`:

- `caddy`: official `caddy:2-alpine` image. Publish `80:80`, `443:443`, and
  `443:443/udp`. Mount `./Caddyfile` read-only at `/etc/caddy/Caddyfile`, and
  named volumes `caddy_data:/data` and `caddy_config:/config`. `depends_on:
  app`. Restart policy `unless-stopped`.
- `app`: built from the existing root `Dockerfile` (which copies the built
  jar). Load app config from the optional `env_file` long syntax
  (`path: .env`, `required: false`), so a clean checkout without `.env` can
  still run `docker compose up dynamodb-local`. Set the DynamoDB Local
  connection through AWS SDK environment variables in `environment`:

  ```yaml
  AWS_ENDPOINT_URL_DYNAMODB: http://dynamodb-local:8000
  AWS_ACCESS_KEY_ID: local
  AWS_SECRET_ACCESS_KEY: local
  AWS_REGION: eu-central-1
  ```

  Mount named volume `app_data:/data` (matching `BASE_DATA_DIR=/data`). Do not
  publish the app port. Restart policy `unless-stopped`.
- `dynamodb-local`: `amazon/dynamodb-local`, run as `user: root` so it can
  write to a fresh root-owned named volume at `/home/dynamodblocal/data`. Run
  `-jar DynamoDBLocal.jar -sharedDb -dbPath /home/dynamodblocal/data`, mount
  `ddb_data:/home/dynamodblocal/data`, and publish `127.0.0.1:8000:8000` so the
  existing local development workflow (`docker compose up dynamodb-local`)
  still works while the service is not publicly exposed on the VPS. Restart
  policy `unless-stopped`.

No Java changes are expected: the non-local `DynamoDbEnhancedClient` uses the
AWS SDK default client, which honors `AWS_ENDPOINT_URL_DYNAMODB`, static
credentials, and region from the environment. The existing `local` profile
remains for local development.

### Caddy

Use Caddy defaults with a minimal `Caddyfile`:

```caddyfile
smort.felixkroemer.com {
    reverse_proxy app:8080
}
```

Automatic HTTPS, HTTP-to-HTTPS redirect, and reverse proxy behavior come from
Caddy's built-in defaults. All paths are forwarded flat to the app.

### Configuration and secrets

- `/opt/smort/.env` on the server contains the existing app variables
  (`OPENAI_API_KEY`, `OPENAI_MODEL`, `AUTH0_*`, `SMORT_ALLOWED_EMAIL`,
  `BASE_DATA_DIR=/data`, `ANALYSIS_DB_DIRECTORY_NAME`, `ANALYSIS_MAX_DB_SIZE`).
- The deploy script does not read or upload `.env`.
- `.env.example` documents the required keys with placeholders.

### Deployment script

Add a separate `scripts/deploy-vps.sh` for the VPS deploy; leave
`scripts/deploy.sh` and the AWS workflow untouched. The VPS script:

1. Build the jar locally with `./mvnw -DskipTests package`.
2. Create `/opt/smort` and `/opt/smort/target` on the server, then copy
   `target/smort-0.0.1-SNAPSHOT.jar` to `/opt/smort/target/` and `Dockerfile`,
   `docker-compose.vps.yaml`, `Caddyfile`, and `.dockerignore` flat to
   `/opt/smort` using `ssh`/`scp`. `.dockerignore` keeps `.env` out of the
   server build context.
3. Run `docker compose -f docker-compose.vps.yaml up -d --build` over SSH in
   `/opt/smort`.

Defaults: host `smort.felixkroemer.com`, user `fekr`, remote dir
`/opt/smort`, overridable with environment variables. The script must never
delete or overwrite the server-side `.env`.

### One-time server setup

Documented concisely in `deploy/README.md`: create the Hetzner CX23 with
Ubuntu 24.04 and SSH key, point the DNS A record, install Docker Engine with
the Compose plugin, create the `fekr` user with Docker access, allow
SSH/80/443 (TCP and UDP 443) in the Hetzner Cloud Firewall, create
`/opt/smort`, copy `.env`, and run the deploy script.

### Out of scope / left to the builder

- Server provisioning automation is not committed to the repo; only the manual
  setup steps in `deploy/README.md`.
- The VPS stack lives in the root `docker-compose.vps.yaml`, while the root
  `docker-compose.yaml` remains the local development compose file.
- Verification commands and smoke-test instructions.

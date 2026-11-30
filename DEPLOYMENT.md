# Deployment

Telemetry deploys as two containers — the **Spring Boot backend** and the
**Nginx-served React dashboard**. The database is external: point it at your own
MySQL server.

```
browser ──▶ dashboard :3000 (nginx)  ──▶  backend :8080 (Spring Boot)  ──▶  your MySQL
                                              ▲
                     Linux machine ── agent ───┘  (Bearer agent token)
```

---

## 1. Prepare the database

On your MySQL server, once:

```sql
CREATE DATABASE telemetry_db CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
CREATE USER 'telemetry'@'%' IDENTIFIED BY '<strong-password>';
GRANT ALL PRIVILEGES ON telemetry_db.* TO 'telemetry'@'%';
FLUSH PRIVILEGES;
```

The schema is created automatically on first boot (`DB_DDL_AUTO=update`).

---

## 2. Quick start

```bash
# Generate a real JWT signing key (Base64, at least 32 bytes)
openssl rand -base64 48

docker compose up -d --build
```

Compose reads `.env` from this directory if present, so you can put the values there
instead of exporting them. That file is gitignored.

| Service  | URL                     | Notes                                 |
|----------|-------------------------|---------------------------------------|
| Dashboard| http://localhost:3000   | React app served by nginx             |
| API      | http://localhost:8080   | Spring Boot                           |
| Health   | http://localhost:8080/actuator/health | Public, used by container healthcheck |

Wait for `{"status":"UP"}` on the health endpoint before using the dashboard.

Stop everything with `docker compose down`.

---

## 3. Environment variables

### Required — the app refuses to start without these

| Variable | Notes |
|---|---|
| `JWT_SECRET` | Base64, ≥ 32 bytes. Generate with `openssl rand -base64 48`. A missing or invalid value fails at startup with a clear message. |
| `DB_PASSWORD` | Password for the database user. |

### Database

| Variable | Default | Notes |
|---|---|---|
| `DB_URL` | `jdbc:mysql://localhost:3306/telemetry_db?...` | Full JDBC URL. Set this to override host/port/name at once. |
| `DB_HOST` | `host.docker.internal` | Compose-only shorthand used to build `DB_URL` |
| `DB_PORT` | `3306` | Compose-only shorthand |
| `DB_NAME` | `telemetry_db` | Compose-only shorthand |
| `DB_USERNAME` | `root` | Database user |
| `DB_DDL_AUTO` | `update` | Hibernate schema mode; use `validate` once stable |
| `DB_CONNECTION_TIMEOUT_MS` | `10000` | Fail fast instead of hanging on a dead database |
| `DB_POOL_SIZE` | `10` | Hikari pool size |
| `DB_SHOW_SQL` | `false` | Log SQL statements |

### Server

| Variable | Default | Notes |
|---|---|---|
| `SERVER_PORT` | `8080` | Also honours `PORT`, which PaaS platforms set automatically |
| `JWT_EXPIRATION_MS` | `86400000` | JWT lifetime (24h) |
| `CORS_ALLOWED_ORIGINS` | `http://localhost:3000,...` | **Must include your deployed dashboard origin** |

### Agent lifecycle / retention

| Variable | Default | Notes |
|---|---|---|
| `AGENT_OFFLINE_THRESHOLD_SECONDS` | `45` | Missed-heartbeat window before an agent shows OFFLINE |
| `AGENT_OFFLINE_MAX_THRESHOLD_SECONDS` | `180` | Upper bound when scaled by the agent's heartbeat interval |
| `AGENT_HEALTH_CHECK_MS` | `15000` | How often the status sweep runs |
| `AGENT_DEFAULT_HEARTBEAT_SECONDS` | `30` | Initial heartbeat interval for new agents |
| `AGENT_DEFAULT_COLLECTOR_INTERVAL_SECONDS` | `15` | Initial collector interval for new agents |
| `TELEMETRY_RETENTION_DAYS` | `14` | Older telemetry is purged nightly |
| `TELEMETRY_RETENTION_CRON` | `0 0 3 * * *` | Retention schedule |

### Dashboard (Vercel)

| Variable | Notes |
|---|---|
| `VITE_API_URL` | The API base URL. **Baked into the bundle at build time** — redeploy after changing it. Must be HTTPS when the dashboard is served over HTTPS. |

Only `VITE_`-prefixed variables reach the browser, so never put secrets there.
Spring does **not** read a `.env` file — only real environment variables. Docker
Compose reads `.env` from this directory; a bare `java -jar` does not.

The compose file maps `host.docker.internal` to the Docker host, so a MySQL running
directly on that machine is reachable as `DB_HOST=host.docker.internal`. For a database
on another server, set `DB_HOST` to its address and drop the `extra_hosts` entry.

### Deploying behind a real hostname

`VITE_API_URL` and `CORS_ALLOWED_ORIGINS` must agree, and both must match how the
browser reaches the API:

```env
VITE_API_URL=https://telemetry.example.com
CORS_ALLOWED_ORIGINS=https://telemetry.example.com
```

Because `VITE_API_URL` is compiled into the bundle, changing it requires a rebuild:

```bash
docker compose up -d --build frontend
```

---

## 4. Register a machine

1. Sign in to the dashboard and open **Access tokens**.
2. Create a token and copy it (shown once).
3. On the Linux host to monitor:

```bash
# Register this machine (headless-friendly)
TELEMETRY_PAT=<your-token> \
TELEMETRY_DEVICE_NAME=web-01 \
java -jar TelemetryAgent-1.0-SNAPSHOT.jar login --server=https://telemetry.example.com

# Start collecting every 15s, heartbeat every 25s
java -jar TelemetryAgent-1.0-SNAPSHOT.jar start --server=https://telemetry.example.com
```

The agent stores its identity in `~/.telemetry/agent.identity`. Use `TELEMETRY_HOME`
to keep several agents on one machine apart, and `--metric=<secs>` / `--heartbeat=<secs>`
to tune intervals.

Network metrics are read from `/proc/net/dev`, so they are Linux-only. On macOS and
Windows the network collector is simply not registered — nothing is faked.

### Running the agent as a service

```ini
[Unit]
Description=Telemetry Agent
After=network-online.target

[Service]
User=telemetry
Environment=TELEMETRY_HOME=/var/lib/telemetry
ExecStart=/usr/bin/java -jar /opt/telemetry/TelemetryAgent-1.0-SNAPSHOT.jar start --server=https://telemetry.example.com
Restart=always

[Install]
WantedBy=multi-user.target
```

Register once as that same user (with the same `TELEMETRY_HOME`) before enabling the unit.

---

## 5. Building images manually

```bash
# Backend
docker build -t telemetry-backend ./TelemetryServer

# Frontend (API URL is a build argument)
docker build -t telemetry-frontend \
  --build-arg VITE_API_URL=http://localhost:8080 \
  ./TelemetryFrontend
```

The backend image is a two-stage build (`maven` → `jre-alpine`) running as a
non-privileged user with a `HEALTHCHECK` against `/actuator/health`.

---

## 6. Operational notes

- **Persistence** — all data lives in your MySQL server. Back it up with
  `mysqldump -u telemetry -p telemetry_db > backup.sql`.
- **Schema** — Hibernate manages the schema (`DB_DDL_AUTO=update`). Safe for this
  scope; production systems with strict change control should move to Flyway.
- **Retention** — a nightly job deletes telemetry older than `TELEMETRY_RETENTION_DAYS`
  so the database does not grow without bound.
- **Offline detection** — a scheduler runs every 30s and marks agents OFFLINE once their
  last heartbeat is older than the threshold.
- **Security** — paths outside the four explicit filter chains are denied by a catch-all
  chain. `/actuator/health` and `/actuator/info` are the only public endpoints. Every
  agent and telemetry read is scoped to the authenticated owner.
- **Logs** — `docker compose logs -f backend`. Agent tokens and telemetry payloads are
  never logged.

---

## 7. Verified end-to-end

This deployment was exercised with two real Linux agents:

- user registration → login (JWT) → PAT creation
- agent `login` (registration) → `start` (heartbeat + telemetry)
- all four collectors (cpu, disk, memory, network) persisted and aggregated in one
  dashboard response
- historical range queries returning real points
- live ONLINE → OFFLINE transition ~90s after an agent stops
- cross-tenant access to another user's agent/telemetry rejected with 404
- unauthenticated `/actuator/env`, `/swagger-ui`, API paths rejected

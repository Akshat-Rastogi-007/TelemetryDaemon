# REST API

Base URL: `http://localhost:8080`. Every response uses the envelope:

```json
{ "data": <payload>, "statusCode": "OK", "message": "..." }
```

Authentication is a Bearer token in the `Authorization` header. Three kinds exist:

| Token | Prefix | Used by |
|---|---|---|
| JWT | (opaque) | Dashboard users |
| Personal Access Token | `pat_` | Registering a new agent |
| Agent token | `agt_` | Telemetry + heartbeat from an agent |

---

## Public

### Register user
```
POST /app/user/register-user/
{"firstName":"Ada","lastName":"Lovelace","email":"ada@example.com","password":"Passw0rd!"}
→ 201 UserResponseDto
```

### Login
```
POST /app/auth/login
{"email":"ada@example.com","password":"Passw0rd!"}
→ 200 { "token": "<jwt>" }
```

---

## Users (JWT)

### Current user
```
GET /app/user/me/
→ 200 { publicId, email, firstName, lastName, registeredAt, personalAccessTokenResponseDtoList[] }
```

### Create access token
```
POST /app/user/pat/register-pat/
{"tokenName":"ci-agent","expirationDate":"2027-12-31T00:00:00"}
→ 201 "<raw pat_ token, shown once>"
```
`expirationDate` is optional; omitting it defaults to 90 days.

### Revoke access token
```
PUT /app/user/pat/revoke-pat/?tokenId=<publicId>
→ 200
```
Only the owner can revoke.

---

## Agents (JWT)

### List agents
```
GET /app/dashboard/agent/all-agents/
→ 200 [AgentResponseDto]
```

### Infrastructure summary
```
GET /app/dashboard/agent/summary/
→ 200 { totalAgents, onlineAgents, offlineAgents }
```

### Get agent
```
GET /app/dashboard/agent/{agentId}
→ 200 AgentResponseDto
```

### Delete agent
```
DELETE /app/dashboard/agent/{agentId}
→ 200
```
Only the owner can delete.

### Update agent configuration (applies without restart)
```
PUT /app/dashboard/agent/{agentId}/config/
{
  "heartbeatIntervalSeconds": 10,
  "collectors": [
    { "collectorId": "cpu",    "enabled": true,  "intervalSeconds": 5 },
    { "collectorId": "memory", "enabled": true,  "intervalSeconds": 20 },
    { "collectorId": "disk",   "enabled": false }
  ]
}
→ 200 { version, heartbeatIntervalSeconds, collectors[] }
```
Every field is optional; omitted values are left unchanged. Each call bumps the
agent's `configVersion`. The agent receives the new config in the response to its
next heartbeat and applies it in place — enabled/disabled collectors and new
intervals take effect with no restart.

Validation: `heartbeatIntervalSeconds` 5–600, `intervalSeconds` 1–3600.

**AgentResponseDto**
```json
{
  "agentId": "ag_0702740a74d34d16bfab",
  "deviceName": "prod-web-01",
  "status": "ONLINE",
  "operatingSystem": "Linux 7.2.9",
  "architecture": "amd64",
  "javaVersion": "21.0.12",
  "version": "1.0",
  "registeredAt": "2026-11-30T16:31:41",
  "lastHeartBeat": "2026-11-30T16:33:02",
  "lastSeenAt": "2026-11-30T16:33:02",
  "installationId": "…",
  "collectors": [{ "collectorId": "cpu", "enabled": true, "intervalSeconds": 10 }],
  "secureKey": ""
}
```
`secureKey` is populated only in the registration response.

---

## Telemetry (JWT)

### Latest metrics, merged across collectors
```
GET /app/telemetry/dashboard/{agentId}
→ 200 {
    "agentId": "ag_…",
    "timestamp": "2026-11-30T16:33:02Z",
    "collectors": [
      { "collectorId": "cpu", "timestamp": "…", "metrics": [MetricResponse] },
      { "collectorId": "disk", … },
      { "collectorId": "memory", … },
      { "collectorId": "network", … }
    ]
  }
```

### Historical series
```
GET /app/telemetry/dashboard/{agentId}/history?metric=cpu.usage&range=1h
→ 200 [ { "timestamp": "…", "value": 42.5 }, … ]
```
`range` ∈ `1h` | `24h` | `7d` (default `1h`). Points are bucketed to at most 240 samples.

Both endpoints are scoped to the owner; another user's agent returns `404`.

---

## Agent-facing (agent token)

### Register agent (uses a PAT, not an agent token)
```
POST /app/agent/register-agent/
Authorization: Bearer pat_…
{"installationId":"…","deviceName":"web-01","version":1.0,
 "javaVersion":"21","operatingSystem":"Linux","architecture":"amd64",
 "collectors":[{"id":"cpu","enabled":true}]}
→ 201 { "agentId": "ag_…", "secureKey": "agt_…", "installationId": "…" }
```

### Submit telemetry
```
POST /app/agent/telemetry/submit/
Authorization: Bearer agt_…
{
  "collectorId": "cpu",
  "timestamp": "2026-11-30T16:33:02Z",
  "metrics": [
    { "name": "cpu.usage", "value": 42.5, "unit": "PERCENT", "timestamp": "…", "attributes": {} }
  ]
}
→ 200
```
Submitting telemetry also refreshes the agent's ONLINE status and last-seen timestamp.

### Heartbeat
```
PUT /app/agent/heartbeat/
Authorization: Bearer agt_…
→ 200
```
Marks the agent ONLINE. An agent missing heartbeats for longer than
`telemetry.agent.offline-threshold-seconds` (default 90s) is set OFFLINE by a scheduler.

---

## Operations

```
GET /actuator/health   → public
GET /actuator/info     → public
```

All other paths are denied unless authenticated.

---

## Status codes

| Code | Meaning |
|---|---|
| 200 | Success |
| 201 | Created |
| 400 | Validation failure |
| 401 | Missing/invalid token |
| 403 | Authenticated but not permitted |
| 404 | Not found (also used to hide other users' resources) |
| 409 | Conflict (e.g. duplicate agent) |
| 500 | Unexpected server error (details are logged, never returned) |

<div align="center">

# Telemetry

**A lightweight, secure, and extensible telemetry platform built with Java and Spring Boot.**

![Java](https://img.shields.io/badge/Java-21-orange)
![Spring Boot](https://img.shields.io/badge/Spring%20Boot-3.x-brightgreen)
![License](https://img.shields.io/badge/License-MIT-blue)
![Status](https://img.shields.io/badge/Version-1.0.0-informational)

</div>

---

## Overview

Telemetry is a self-hosted observability platform made up of two independent applications:

| Component | Description |
|---|---|
| **Telemetry Agent** | A lightweight Java agent responsible for system metric collection, telemetry processing, buffering, and secure delivery. |
| **Telemetry Server** | A Spring Boot backend responsible for agent authentication, telemetry ingestion, storage, and exposing APIs for visualization. |

The platform is built around **Clean Architecture**, **SOLID principles**, and modular design practices, with the goal of staying extensible as new collectors, transports, and storage backends are added.

The agent is designed to keep operating through temporary network failures, using telemetry buffering and an automatic recovery flow once connectivity returns.

---

## Table of Contents

- [Architecture](#architecture)
- [Features](#features)
    - [Telemetry Agent](#telemetry-agent)
    - [Telemetry Server](#telemetry-server)
- [Tech Stack](#tech-stack)
- [Design Principles](#design-principles)
- [Documentation](#documentation)
- [Project Status & Roadmap](#project-status--roadmap)
- [License](#license)

---

## Architecture

Telemetry follows an agent → server pipeline. Metrics move from collectors, through a scheduler and reporters, into a dispatcher that manages the connection lifecycle, buffers on disconnect, and flushes to the server once reconnected.

```mermaid
flowchart TD
    subgraph Agent["Telemetry Agent"]
        A[Collectors] --> B[Collector Scheduler]
        B --> C[Reporters]
        C --> D[Telemetry Dispatcher]
        D -->|Connected| E[Telemetry Transport]
        D -->|Disconnected| F[Buffer Pipeline]
        E --> F
        F --> G[Buffer Storage]
        G -.->|on reconnect: recovery flow| E
    end

    E -->|HTTP Transport| H[Telemetry Server]

    style Agent fill:#111,stroke:#666,color:#fff
    style H fill:#111,stroke:#666,color:#fff
```

**Flow summary:**
1. **Collectors** (CPU, Memory, Disk) gather raw metrics on a schedule.
2. The **Collector Scheduler** triggers each collector at its configured interval.
3. **Reporters** package collected metrics into telemetry payloads.
4. The **Telemetry Dispatcher** routes payloads based on connection state:
    - **Connected** → sent directly over the **Telemetry Transport** (HTTP).
    - **Disconnected** → routed into the **Buffer Pipeline** and held in **Buffer Storage**.
5. On reconnect, the **Telemetry Recovery Flow** drains buffered batches back through the transport, oldest-first, with overflow handling if the buffer fills.
6. The **Telemetry Server** ingests, authenticates, and stores incoming telemetry via **HTTP Transport**.

---

## Features

### Telemetry Agent

**Configuration & Identity**
- Configuration loading pipeline with multiple sources (arguments, properties, defaults)
- Identity persistence
- Agent registration
- Secure authentication

**Collector System**
- Independent, extensible collector architecture
- Collector registration
- Scheduled metric collection
- Platform-specific metric collection

  Supported collectors: **CPU**, **Memory**, **Disk**

**Telemetry Pipeline**
- Reporter-based telemetry processing
- Telemetry Dispatcher
- Pluggable transport layer
- JSON serialization
- HTTP telemetry transport

**Reliability Features**
- Heartbeat service
- Connection state management
- Observer-based state notification
- Telemetry buffering with overflow handling (oldest-batch eviction)
- Automatic telemetry recovery after reconnect

### Telemetry Server

**Authentication**
- JWT authentication
- Personal Access Token (PAT) authentication
- Agent token authentication
- Multiple Spring Security filter chains

**Telemetry Processing**
- Telemetry ingestion API
- Agent management APIs
- Dashboard APIs
- Latest-metrics cache

---

## Tech Stack

**Backend**
- Java 21 · Spring Boot 3.x · Spring Security · Spring Modulith · Spring Data JPA · Hibernate

**Agent**
- Java 21 · Java HTTP Client · `ScheduledExecutorService`
- Custom collector framework
- Observer, Strategy, and Command patterns

**Database**
- MySQL

**Build Tool**
- Maven

---

## Design Principles

Telemetry is built around:
- SOLID principles
- Clean Architecture
- Dependency injection
- Interface-driven design
- Separation of responsibilities
- Event-driven components

**Design patterns in use:** Observer · Strategy · Command · Factory · Registry

---

## Documentation

- 📘 [Architecture](Architecture.md)
- 📙 [REST API](API.md)
- 🚀 [Deployment](DEPLOYMENT.md)

---

## Quick start

Point Telemetry at your MySQL server, then start the backend and dashboard:

```bash
export DB_HOST=your-mysql-host DB_USERNAME=telemetry DB_PASSWORD=...
export JWT_SECRET=$(openssl rand -base64 48)
docker compose up -d --build
```

Dashboard: http://localhost:3000 · API: http://localhost:8080

Then sign in, create an Access Token, and register a Linux machine:

```bash
TELEMETRY_PAT=<token> java -jar TelemetryAgent-1.0-SNAPSHOT.jar login --server=http://localhost:8080
java -jar TelemetryAgent-1.0-SNAPSHOT.jar start --server=http://localhost:8080
```

---

## Project Status

**Current version: `v1.0.0` — working end-to-end showcase build.**

**Agent**
- ✅ Collector framework (CPU, memory, disk, network)
- ✅ `login` / `start` / `logout` / `version` / `help` CLI
- ✅ Scheduled collection on a dedicated thread pool
- ✅ Heartbeat, connection state, buffering and replay after reconnect
- ✅ Identity persistence; headless registration via `TELEMETRY_PAT`
- ✅ HTTP transport with timeouts; no token or payload logging

**Server**
- ✅ JWT, PAT and agent-token authentication (separate filter chains)
- ✅ Telemetry **persisted** to MySQL, one batch per collector
- ✅ Latest metrics **aggregated across all collectors** in one response
- ✅ Historical range queries (1h / 24h / 7d) with server-side bucketing
- ✅ Per-user ownership enforced on every agent and telemetry read
- ✅ Heartbeat-based online/offline detection (scheduled)
- ✅ Telemetry retention job
- ✅ Validation, safe error responses, catch-all security chain

**Dashboard**
- ✅ Overview with fleet statistics and recent activity
- ✅ Agent list with search, filtering, sorting
- ✅ Agent detail: live KPIs, CPU / memory / network charts, filesystem breakdown,
  system info, collectors, connectivity
- ✅ Time-range selector (1h / 24h / 7d) over real historical data
- ✅ Loading skeletons, empty states, error states, toasts, confirm dialogs
- ✅ Responsive dark UI with sidebar navigation

**Deployment**
- ✅ Multi-stage Dockerfiles for backend and frontend
- ✅ `docker-compose.yml` for backend + dashboard against an external MySQL
- ✅ Environment-driven configuration and configurable CORS
- ✅ Health endpoint and documented operations

### Not in this scope
SSH terminal, alerting, remote agent reconfiguration and agent auto-update are
deliberately out of scope for this build (see the roadmap discussion in
`PROJECT_STATUS.md`).

### Future
- WebSocket streaming instead of polling
- Alert engine and notifications
- Remote collector configuration and agent auto-update
- Flyway migrations instead of Hibernate schema updates

---

## License

Distributed under the [MIT License](LICENSE).
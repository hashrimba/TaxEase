# TaxEase

TaxEase is a Java 17 and Spring Boot 3 REST API for registered sellers to manage GST invoices, track monthly sales, and calculate annual income tax.

**Java 17 · Spring Boot 3.5 · Spring Security (JWT) · Spring Data JPA · Flyway · MySQL 8.4 · Actuator**

[Quick Start](#quick-start) · [Docs Home](docs/README.md) · [API Guide](docs/API.md) · [Architecture](docs/ARCHITECTURE.md) · [Diagrams](docs/diagrams/README.md) · [Tests](#build-and-test)

![TaxEase request flow through Spring Security and MVC to MySQL](docs/diagrams/system.svg)

[Open full size](docs/diagrams/system.svg) · [Excalidraw source](docs/diagrams/system.excalidraw)

## What it does

| Module | Endpoints | Summary |
| --- | ---: | --- |
| [Auth & Profile](docs/API.md#accounts-and-sessions) | 5 | Signup, login (with lockout & Resilience4j rate limit), profile, paired refresh rotation, logout revocation. |
| [GST Invoices](docs/API.md#invoices-and-monthly-sales) | 7 | Create/edit/delete drafts, yearly per-user numbering, status transitions, paginated filters, monthly summary. |
| [Income Tax](docs/API.md#annual-tax-and-history) | 2 | Progressive 7-slab calculation, 75,000 standard deduction, rebate up to 12L, 4% cess, saved history. |

## Quick Start

### Option 1: Docker Compose (App + MySQL 8.4)
Pass the required environment variables via an env file (e.g. `.env` or `.env.local`):
```bash
docker compose --env-file .env.local up -d --build
```
Or pass them inline:
```bash
MYSQL_ROOT_PASSWORD=<root_password> DB_PASSWORD=<password> JWT_SECRET=<32+_char_secret> \
  docker compose up -d --build
```
Check container status and readiness:
```bash
docker compose ps
curl http://127.0.0.1:8080/actuator/health/readiness
```

### Option 2: Local JVM + MySQL Docker Container (Debian WSL)
1. Start MySQL 8.4 (one-time):
   ```bash
   docker run -d \
     --name taxease-mysql \
     -e MYSQL_ROOT_PASSWORD=<root_password> \
     -e MYSQL_DATABASE=taxease \
     -e MYSQL_USER=taxease \
     -e MYSQL_PASSWORD=<password> \
     -p 3306:3306 \
     -v taxease-mysql-data:/var/lib/mysql \
     mysql:8.4
   ```
   Lifecycle: `docker start|stop|restart taxease-mysql` · `docker logs -f taxease-mysql`.
2. Export `DB_URL`, `DB_USER`, `DB_PASSWORD`, and `JWT_SECRET` (see [Local Deployment](docs/DEPLOYMENT.md) for H2 testing mode too), then run:
   ```powershell
   .\mvnw.cmd spring-boot:run
   ```
   Flyway automatically runs migrations `V1`–`V4` on startup.

### Explore the API
- **Swagger UI**: `http://localhost:8080/swagger-ui/index.html`
- **OpenAPI JSON**: `http://localhost:8080/v3/api-docs`
- **Health & DB Readiness**: `http://localhost:8080/actuator/health/readiness`
- **Postman Collection**: [TaxEase.postman_collection.json](postman/TaxEase.postman_collection.json)

## Build and Test
TaxEase includes the Maven Wrapper (`mvnw` / `mvnw.cmd`), and tests run against in-memory H2 (MySQL mode) with no external DB required:
```powershell
.\mvnw.cmd test
```
See [Maven Workflows](docs/MAVEN.md) and [Docker Workflows](docs/DOCKER.md) for more commands.

## Documentation Map

| Guide | Purpose |
| --- | --- |
| [Docs Home](docs/README.md) | Feature-by-feature onboarding map |
| [API Guide](docs/API.md) | Routes, sample payloads, expected totals, error codes |
| [Architecture](docs/ARCHITECTURE.md) | Layers, locking, GST rounding, invoice lifecycle, tax slabs |
| [Data Model](docs/DATA-MODEL.md) | ERD, unique constraints, Flyway migrations V1–V4 |
| [Java Classes](docs/CLASSES.md) | Class relationships across auth, invoice, and tax modules |
| [Request Sequences](docs/SEQUENCES.md) | End-to-end flows for each operation |
| [Local Deployment](docs/DEPLOYMENT.md) | Env vars, H2 console mode, Actuator probes |
| [Design Decisions](docs/DECISIONS.md) | Key technical trade-offs |

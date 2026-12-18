# Local Deployment

[Home](../README.md) · [Docker Workflows](DOCKER.md) · [Maven Workflows](MAVEN.md) · [Actuator Health](http://localhost:8080/actuator/health/readiness)

![Docker Compose deployment with MySQL 8.4](diagrams/deployment.svg)

[Open full size](diagrams/deployment.svg) · [Excalidraw source](diagrams/deployment.excalidraw)

## Environment Variables

See [.env.example](../.env.example) for template values. Keep local secrets in `.env` or `.env.local` (both are gitignored).

| Variable | Default | Purpose |
| --- | --- | --- |
| `DB_URL` | `jdbc:mysql://localhost:3306/taxease` | JDBC URL (`mysql` in Compose, `localhost` on host) |
| `DB_USER` | `taxease` | Database username |
| `DB_PASSWORD` | *(required)* | Database password |
| `JWT_SECRET` | *(required)* | HS256 signing key (at least 32 characters) |
| `JWT_ACCESS_TOKEN_SECONDS` | `1800` | Access and refresh TTL in seconds (30 min) |
| `MODE` | `mysql` | Set to `h2` to permit `/h2-console/**` |
| `H2_CONSOLE_ENABLED` | `false` | Set to `true` when inspecting H2 in browser |
| `BIND_ADDRESS` | `127.0.0.1` | Set to `0.0.0.0` inside Docker containers |

## Run with Docker Compose

```bash
docker compose up -d --build
```
Compose starts `mysql:8.4`, waits until `mysqladmin ping` is healthy, and starts `app` (built via the two-stage [Dockerfile](../Dockerfile)).

## Run Locally (Host JVM / Eclipse)

### With MySQL in Docker
1. Start the `taxease-mysql` container (see [README](../README.md#option-2-local-jvm--mysql-docker-container-debian-wsl)).
2. Set `DB_URL`, `DB_USER`, `DB_PASSWORD`, and `JWT_SECRET` in your shell or Eclipse Run Configuration.
3. Run `TaxEaseApplication` (or `.\mvnw.cmd spring-boot:run`). Flyway runs `V1`–`V4` automatically.

### With In-Memory H2 (Quick Local Testing)
Set these environment variables in your Eclipse Run Configuration:
- `DB_URL` = `jdbc:h2:mem:taxease;MODE=MySQL;DATABASE_TO_LOWER=TRUE;DB_CLOSE_DELAY=-1`
- `DB_USER` = `sa`
- `DB_PASSWORD` = `sa`
- `JWT_SECRET` = `<32+-char-secret>`
- `MODE` = `h2`
- `H2_CONSOLE_ENABLED` = `true`

Then open `http://localhost:8080/h2-console` (or `/swagger-ui/index.html`).

## Health Checks

- `GET /actuator/health` — overall health + `db` status
- `GET /actuator/health/readiness` — `readinessState` + `db` liveness (used by [scripts/healthcheck.sh](../scripts/healthcheck.sh))
- `GET /actuator/health/liveness` — `livenessState`

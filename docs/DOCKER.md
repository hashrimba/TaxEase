# Docker & Compose Workflows

## 1. Build the Image (`Dockerfile`)
`Dockerfile` has two stages (`build` and `runtime`):
```bash
docker build -t taxease-app .
```

## 2. Run with Docker Compose (`compose.yaml`)
Start MySQL 8.4 and the TaxEase app (rebuilding if code changed):
```bash
docker compose up -d --build
```

Check container status and health:
```bash
docker compose ps
```

View app logs:
```bash
docker compose logs -f app
```

Stop containers (keeps MySQL volume):
```bash
docker compose down
```

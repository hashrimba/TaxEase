#!/usr/bin/env bash
set -euo pipefail

URL="${1:-http://127.0.0.1:8080/actuator/health/readiness}"

curl -fsS \
  --connect-timeout 3 \
  --max-time 5 \
  "$URL" > /dev/null

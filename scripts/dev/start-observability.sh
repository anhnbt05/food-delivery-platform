#!/usr/bin/env bash
# Start observability stack (Prometheus, Grafana, Loki, Promtail, Jaeger)
# Usage: ./scripts/dev/start-observability.sh

set -euo pipefail

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/../.." && pwd)"

echo "=== Starting Observability Stack ==="
cd "$ROOT_DIR/infrastructure/observability"
docker compose up -d

echo ""
echo "============================================"
echo "  Observability stack started!"
echo "============================================"
echo ""
echo "  Dashboards:"
echo "    Grafana:     http://localhost:3005  (admin/admin)"
echo "    Prometheus:  http://localhost:9090"
echo "    Jaeger UI:   http://localhost:16686"
echo "    Loki:        http://localhost:3100"
echo ""

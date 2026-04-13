#!/usr/bin/env bash
# Stop all infrastructure containers
# Usage: ./scripts/dev/stop-infra.sh

set -euo pipefail

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/../.." && pwd)"
INFRA_DIR="$ROOT_DIR/infrastructure"

echo "=== Stopping all infrastructure ==="

echo ">>> Stopping Kong Gateway..."
cd "$ROOT_DIR/gateway/kong" && docker compose down 2>/dev/null || true

echo ">>> Stopping Redis..."
cd "$INFRA_DIR/redis" && docker compose down 2>/dev/null || true

echo ">>> Stopping Kafka..."
cd "$INFRA_DIR/kafka" && docker compose down 2>/dev/null || true

echo ">>> Stopping Restaurant DB..."
cd "$INFRA_DIR/databases/restaurant-db" && docker compose down 2>/dev/null || true

echo ">>> Stopping Payment DB..."
cd "$INFRA_DIR/databases/payment-db" && docker compose down 2>/dev/null || true

echo ">>> Stopping Order DB..."
cd "$INFRA_DIR/databases/order-db" && docker compose down 2>/dev/null || true

echo ">>> Stopping User DB..."
cd "$INFRA_DIR/databases/user-db" && docker compose down 2>/dev/null || true

echo ""
echo "=== All infrastructure stopped ==="

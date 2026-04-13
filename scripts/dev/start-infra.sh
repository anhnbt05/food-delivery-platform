#!/usr/bin/env bash
# Start all infrastructure containers for local development
# Usage: ./scripts/dev/start-infra.sh

set -euo pipefail

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/../.." && pwd)"
INFRA_DIR="$ROOT_DIR/infrastructure"

echo "=== Creating Docker network ==="
docker network create food-delivery-network 2>/dev/null || echo "Network already exists"

echo ""
echo "=== Starting Databases ==="

echo ">>> Starting User DB (PostgreSQL - port 5433)..."
cd "$INFRA_DIR/databases/user-db"
cp -n .env.example .env 2>/dev/null || true
docker compose up -d

echo ">>> Starting Order DB (PostgreSQL - port 5434)..."
cd "$INFRA_DIR/databases/order-db"
cp -n .env.example .env 2>/dev/null || true
docker compose up -d

echo ">>> Starting Payment DB (PostgreSQL - port 5435)..."
cd "$INFRA_DIR/databases/payment-db"
cp -n .env.example .env 2>/dev/null || true
docker compose up -d

echo ">>> Starting Restaurant DB (MongoDB - port 27017)..."
cd "$INFRA_DIR/databases/restaurant-db"
cp -n .env.example .env 2>/dev/null || true
docker compose up -d

echo ""
echo "=== Starting Kafka ==="
cd "$INFRA_DIR/kafka"
cp -n .env.example .env 2>/dev/null || true
docker compose up -d

echo ""
echo "=== Starting Redis ==="
cd "$INFRA_DIR/redis"
cp -n .env.example .env 2>/dev/null || true
docker compose up -d

echo ""
echo "=== Starting Kong API Gateway ==="
cd "$ROOT_DIR/gateway/kong"
docker compose up -d

echo ""
echo "============================================"
echo "  Infrastructure started successfully!"
echo "============================================"
echo ""
echo "  Services:"
echo "    Kong Gateway:    http://localhost:8000"
echo "    Kong Admin:      http://localhost:8001"
echo "    Kafka UI:        http://localhost:8080"
echo "    User DB:         localhost:5433"
echo "    Order DB:        localhost:5434"
echo "    Payment DB:      localhost:5435"
echo "    MongoDB:         localhost:27017"
echo "    Redis:           localhost:6379"
echo ""
echo "  Run 'scripts/dev/start-observability.sh' to start monitoring stack"
echo ""

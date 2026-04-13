# Food Delivery Microservices Platform

> Event-Driven Microservices Architecture cho hệ thống giao đồ ăn

## Quick Start

### 1. Khởi động Infrastructure
```bash
./scripts/dev/start-infra.sh
```

### 2. Khởi động Observability (tuỳ chọn)
```bash
./scripts/dev/start-observability.sh
```

### 3. Chạy từng Service
```bash
# User Service (port 8081)
cd services/user-service && mvn spring-boot:run

# Restaurant Service (port 8082)
cd services/restaurant-service && mvn spring-boot:run

# Order Service (port 8083)
cd services/order-service && mvn spring-boot:run

# Payment Service (port 8084)
cd services/payment-service && mvn spring-boot:run
```

### 4. Dừng Infrastructure
```bash
./scripts/dev/stop-infra.sh
```

## Architecture

| Service | Tech | Port | Database |
|---------|------|------|----------|
| User Service | Java (Spring Boot) | 8081 | PostgreSQL (5433) |
| Restaurant Service | Java (Spring Boot) | 8082 | MongoDB (27017) |
| Order Service | Java (Spring Boot) | 8083 | PostgreSQL (5434) |
| Payment Service | Java (Spring Boot) | 8084 | PostgreSQL (5435) |
| Dispatch Service | Go (planned) | 8085 | Redis (6379) |
| Notification Service | Node.js (planned) | 3001 | - |

## Infrastructure

| Component | Port | URL |
|-----------|------|-----|
| Kong API Gateway | 8000 | http://localhost:8000 |
| Kong Admin | 8001 | http://localhost:8001 |
| Kafka UI | 8080 | http://localhost:8080 |
| Grafana | 3005 | http://localhost:3005 |
| Prometheus | 9090 | http://localhost:9090 |
| Jaeger | 16686 | http://localhost:16686 |

## Documentation

| File | Nội dung |
|------|----------|
| [01-architecture.md](01-architecture.md) | Kiến trúc tổng thể, C4 diagrams |
| [02-services.md](02-services.md) | Đặc tả từng service, DB schema, API |
| [03-events-saga.md](03-events-saga.md) | Kafka topics, Saga pattern |
| [04-devops.md](04-devops.md) | K8s, CI/CD, Observability |
| [05-repo-standards.md](05-repo-standards.md) | Coding conventions, Git workflow |

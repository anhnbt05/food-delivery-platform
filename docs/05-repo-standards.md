# Phần 5: Repo Structure & Development Standards

## 5.1 Cấu trúc Thư mục Monorepo (Chi tiết)

```
food-delivery-microservices/
│
├── README.md                          # Project overview & quick start guide
├── Makefile                           # Top-level commands (make dev, make test, make lint)
├── .gitignore
├── .editorconfig                      # Consistent formatting across IDEs
│
├── .github/
│   ├── workflows/
│   │   ├── ci-java.yml                # CI pipeline for Java services
│   │   ├── ci-go.yml                  # CI pipeline for Go services
│   │   ├── ci-node.yml                # CI pipeline for Node.js services
│   │   └── ci-shared.yml              # Lint proto files, validate Helm charts
│   ├── PULL_REQUEST_TEMPLATE.md
│   └── CODEOWNERS
│
├── docs/                              # Architecture documents
│   ├── architecture.md                # This SADD document
│   ├── adr/                           # Architecture Decision Records
│   │   ├── 001-monorepo-strategy.md
│   │   ├── 002-kafka-over-rabbitmq.md
│   │   ├── 003-kong-api-gateway.md
│   │   └── 004-polyglot-persistence.md
│   └── api/                           # OpenAPI specs (generated)
│
├── protos/                            # Shared gRPC Protocol Buffers
│   ├── buf.yaml                       # Buf CLI config for linting/breaking change detection
│   ├── user/
│   │   └── v1/
│   │       └── user.proto
│   ├── restaurant/
│   │   └── v1/
│   │       └── restaurant.proto
│   ├── order/
│   │   └── v1/
│   │       └── order.proto
│   └── common/
│       └── v1/
│           └── types.proto            # Shared types (Address, Money, Pagination)
│
├── services/
│   ├── user-service/                  # Java (Spring Boot)
│   │   ├── Dockerfile
│   │   ├── pom.xml
│   │   ├── skaffold.yaml
│   │   └── src/
│   │       ├── main/java/com/fooddelivery/user/
│   │       │   ├── UserServiceApplication.java
│   │       │   ├── config/
│   │       │   ├── controller/        # REST Controllers
│   │       │   ├── service/           # Business Logic
│   │       │   ├── repository/        # JPA Repositories
│   │       │   ├── model/             # JPA Entities
│   │       │   ├── dto/               # Request/Response DTOs
│   │       │   ├── grpc/              # gRPC Server implementations
│   │       │   ├── kafka/             # Kafka Producers/Consumers
│   │       │   └── exception/         # Custom exceptions & handlers
│   │       └── test/
│   │
│   ├── restaurant-service/            # Java (Spring Boot)
│   │   ├── Dockerfile
│   │   ├── pom.xml
│   │   ├── skaffold.yaml
│   │   └── src/                       # (Same structure as user-service)
│   │
│   ├── order-service/                 # Java (Spring Boot)
│   │   ├── Dockerfile
│   │   ├── pom.xml
│   │   ├── skaffold.yaml
│   │   └── src/
│   │       ├── main/java/com/fooddelivery/order/
│   │       │   ├── ...
│   │       │   ├── saga/              # Saga event handlers
│   │       │   ├── outbox/            # Outbox pattern implementation
│   │       │   └── statemachine/      # Order state machine config
│   │       └── test/
│   │
│   ├── payment-service/               # Java (Spring Boot)
│   │   ├── Dockerfile
│   │   ├── pom.xml
│   │   ├── skaffold.yaml
│   │   └── src/
│   │
│   ├── dispatch-service/              # Go
│   │   ├── Dockerfile
│   │   ├── go.mod
│   │   ├── go.sum
│   │   ├── skaffold.yaml
│   │   ├── cmd/
│   │   │   └── server/
│   │   │       └── main.go
│   │   └── internal/
│   │       ├── handler/               # HTTP/WebSocket handlers
│   │       ├── service/               # Business logic (matching algorithm)
│   │       ├── repository/            # Redis operations
│   │       ├── kafka/                 # Kafka consumer/producer
│   │       ├── grpc/                  # gRPC client to Order Service
│   │       └── config/
│   │
│   └── notification-service/          # Node.js
│       ├── Dockerfile
│       ├── package.json
│       ├── skaffold.yaml
│       └── src/
│           ├── index.js
│           ├── kafka/                 # Kafka consumers
│           ├── sse/                   # SSE endpoint handlers
│           ├── websocket/             # WebSocket handlers
│           └── config/
│
├── deployments/
│   ├── helm/
│   │   ├── Chart.yaml                 # Umbrella Helm chart
│   │   ├── values.yaml                # Default values
│   │   ├── values-dev.yaml            # Dev environment overrides
│   │   ├── values-staging.yaml
│   │   ├── values-prod.yaml
│   │   └── charts/
│   │       ├── user-service/
│   │       │   ├── Chart.yaml
│   │       │   ├── values.yaml
│   │       │   └── templates/
│   │       │       ├── deployment.yaml
│   │       │       ├── service.yaml
│   │       │       ├── hpa.yaml
│   │       │       ├── configmap.yaml
│   │       │       └── ingress.yaml
│   │       ├── order-service/
│   │       ├── restaurant-service/
│   │       ├── payment-service/
│   │       ├── dispatch-service/
│   │       └── notification-service/
│   │
│   ├── argocd/
│   │   ├── application.yaml           # Root ArgoCD Application
│   │   └── applicationset.yaml        # Auto-generate apps per service
│   │
│   ├── infrastructure/
│   │   ├── kafka/                     # Kafka Helm values / Strimzi operator
│   │   ├── postgresql/               # PostgreSQL Helm values
│   │   ├── mongodb/                   # MongoDB Helm values
│   │   ├── redis/                     # Redis Helm values
│   │   └── kong/                      # Kong Ingress Controller config
│   │
│   └── observability/
│       ├── prometheus/                # Prometheus config + alert rules
│       ├── grafana/                   # Grafana dashboards JSON
│       ├── loki/                      # Loki + Promtail config
│       └── jaeger/                    # Jaeger deployment
│
└── scripts/
    ├── local-setup.sh                 # One-command local K8s setup
    ├── seed-data.sh                   # Load sample restaurant/menu data
    └── generate-protos.sh             # Generate code from .proto files
```

---

## 5.2 Coding Conventions

### Java (Spring Boot) Services

| Rule | Standard |
|------|----------|
| Java Version | 21 (LTS) |
| Build Tool | Maven |
| Package Structure | `com.fooddelivery.{service}.{layer}` |
| Naming | Classes: PascalCase, Methods: camelCase |
| REST Response | `ResponseEntity<ApiResponse<T>>` wrapper |
| Error Handling | `@ControllerAdvice` global exception handler |
| Logging | SLF4J + Logback, structured JSON format |
| Testing | JUnit 5 + Mockito + Testcontainers |

### Go (Dispatch Service)

| Rule | Standard |
|------|----------|
| Go Version | 1.22+ |
| Project Layout | `cmd/` + `internal/` (Standard Go layout) |
| Error Handling | Explicit error returns, no panic in business |
| Logging | `slog` (structured logging, stdlib) |
| Testing | `go test` + `testify` |
| Linting | `golangci-lint` |

### Node.js (Notification Service)

| Rule | Standard |
|------|----------|
| Node Version | 20 LTS |
| Language | TypeScript |
| Package Manager | npm |
| Logging | `pino` (structured JSON) |
| Testing | Jest |
| Linting | ESLint + Prettier |

---

## 5.3 Git Workflow

### Branch Strategy: GitHub Flow (Simplified)

```
main (production-ready, protected)
  └── feature/FD-123-add-order-api
  └── feature/FD-124-dispatch-matching
  └── fix/FD-130-payment-timeout
```

### Commit Message Convention (Conventional Commits)

```
<type>(<scope>): <description>

feat(order): add order cancellation endpoint
fix(dispatch): handle redis connection timeout
docs(arch): update saga sequence diagram
chore(ci): add trivy security scan step
```

| Type | Khi nào dùng |
|------|-------------|
| `feat` | Tính năng mới |
| `fix` | Sửa bug |
| `docs` | Thay đổi tài liệu |
| `refactor` | Refactor code không thay đổi behavior |
| `test` | Thêm/sửa test |
| `chore` | CI/CD, build, dependencies |

### Pull Request Rules

- Mỗi PR phải có ít nhất 1 reviewer approve.
- CI pipeline (lint + test) phải PASS.
- PR description phải mô tả **What** và **Why**.
- Squash merge vào `main`.

---

## 5.4 Lộ trình Triển khai (Implementation Roadmap)

| Phase | Tên | Thời gian | Deliverables | Owner |
|-------|-----|-----------|-------------|-------|
| 1 | Architecture & Design | Tuần 1-2 | SADD document (tài liệu này), ADRs, Proto definitions | All |
| 2 | Platform Foundation | Tuần 2-4 | Repo structure, Local K8s, CI pipeline, Helm charts, Infra (Kafka/DB/Redis) | DevOps |
| 3 | Core Services (MVP) | Tuần 4-8 | User auth, Restaurant CRUD, Order creation, Payment flow | SWE 1 & 2 |
| 4 | Real-time & Dispatch | Tuần 6-8 | Driver tracking, Matching, Notification push | DevOps/SWE |
| 5 | Integration & Saga | Tuần 8-10 | End-to-end order flow, Saga compensation, Error handling | All |
| 6 | Observability & GitOps | Tuần 9-11 | Prometheus, Grafana, Loki, Jaeger, ArgoCD | DevOps |
| 7 | Polish & Demo | Tuần 11-12 | Client apps (MVP), Load testing, Documentation | All |

---

## Câu hỏi Mở cho Review

> [!IMPORTANT]
> Bạn hãy review toàn bộ 5 phần tài liệu (01 đến 05) và cho tôi biết:

1. **Mức độ chi tiết:** Bản thiết kế này đã đủ rõ ràng và đầy đủ cho team bắt tay vào code chưa?
2. **Tech Stack:** Có adjustment nào về lựa chọn công nghệ không?
3. **Phân công:** Roadmap và phân công owner có hợp lý không?
4. **Approve?** Nếu đồng ý, tôi sẽ bắt đầu Phase 2 - tạo cấu trúc thư mục và các file config nền tảng trong repo.

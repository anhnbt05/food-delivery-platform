# Phần 4: DevOps & Infrastructure (Production-Grade)

## 4.1 Kubernetes Architecture

### Namespace Strategy

| Namespace | Chứa | Mục đích |
|-----------|------|----------|
| `food-app` | Tất cả microservices + Kong | Application workloads |
| `kafka` | Kafka brokers, Zookeeper | Event Bus |
| `databases` | PostgreSQL, MongoDB, Redis | Stateful data stores |
| `observability` | Prometheus, Grafana, Loki, Jaeger | Monitoring stack |
| `argocd` | ArgoCD server | GitOps CD |

### K8s Resource Requirements (Per Service)

| Service | CPU Request | CPU Limit | Memory Request | Memory Limit | Replicas |
|---------|-----------|----------|---------------|-------------|----------|
| User Service | 250m | 500m | 256Mi | 512Mi | 2 |
| Restaurant Service | 250m | 500m | 256Mi | 512Mi | 2 |
| Order Service | 500m | 1000m | 512Mi | 1Gi | 3 |
| Payment Service | 250m | 500m | 256Mi | 512Mi | 2 |
| Dispatch Service | 500m | 1000m | 128Mi | 256Mi | 3 |
| Notification Service | 250m | 500m | 128Mi | 256Mi | 2 |
| Kong Gateway | 500m | 1000m | 256Mi | 512Mi | 2 |

### Health Checks (Liveness & Readiness Probes)

Mỗi service PHẢI expose:
- **Liveness Probe:** `GET /health/live` → K8s restart container nếu fail.
- **Readiness Probe:** `GET /health/ready` → K8s ngừng route traffic nếu fail (VD: DB connection lost).

### Horizontal Pod Autoscaler (HPA)

```yaml
# Ví dụ HPA cho Order Service
apiVersion: autoscaling/v2
kind: HorizontalPodAutoscaler
metadata:
  name: order-service-hpa
spec:
  scaleTargetRef:
    apiVersion: apps/v1
    kind: Deployment
    name: order-service
  minReplicas: 2
  maxReplicas: 10
  metrics:
    - type: Resource
      resource:
        name: cpu
        target:
          type: Utilization
          averageUtilization: 70
```

---

## 4.2 CI/CD Pipeline

### CI Pipeline (GitHub Actions) - Chạy mỗi Pull Request

```mermaid
graph LR
    A["PR Created"] --> B["Lint & Format Check"]
    B --> C["Unit Tests"]
    C --> D["Integration Tests (Testcontainers)"]
    D --> E["SonarQube Code Analysis"]
    E --> F["Build Docker Image"]
    F --> G["Trivy Security Scan"]
    G --> H["Push to Container Registry"]
    H --> I["Update Helm Chart image tag"]
```

**Chi tiết từng bước:**

| Step | Tool | Mô tả |
|------|------|--------|
| Lint | Checkstyle (Java), golangci-lint (Go), ESLint (Node) | Enforce coding standards |
| Unit Test | JUnit 5 (Java), go test (Go), Jest (Node) | Business logic tests |
| Integration Test | Testcontainers | Spin up real DB/Kafka in Docker for testing |
| Code Quality | SonarQube | Code coverage, technical debt, code smells |
| Docker Build | Docker Buildx | Multi-stage build, minimal image size |
| Security Scan | Trivy | Scan image for CVE vulnerabilities |
| Registry | Docker Hub / GitHub Container Registry | Push tagged image |

### CD Pipeline (GitOps with ArgoCD)

```mermaid
graph LR
    A["CI pushes new image tag"] --> B["Update Helm values.yaml in Git"]
    B --> C["ArgoCD detects Git change"]
    C --> D["ArgoCD syncs to K8s cluster"]
    D --> E["Rolling Update (zero-downtime)"]
    E --> F["Health check passes"]
    F --> G["Deployment complete"]
```

**ArgoCD Configuration:**
- **Sync Policy:** Auto-sync enabled, self-heal enabled.
- **Strategy:** Rolling Update (maxSurge=1, maxUnavailable=0) → Zero downtime.
- **Rollback:** ArgoCD giữ lịch sử deployment, 1-click rollback nếu lỗi.

---

## 4.3 Local Development Environment

### Developer Workflow

```
1. Clone repo
2. make local-setup          # Start Kind cluster + install infra (Kafka, DB, Redis)
3. make dev service=order    # Skaffold dev mode: auto-build + hot-reload
4. Code, save → tự động deploy vào local K8s
5. make logs service=order   # Xem logs
6. make test service=order   # Run tests
```

### Local K8s Stack

| Component | Tool | Mục đích |
|-----------|------|----------|
| K8s Cluster | Kind (Kubernetes in Docker) | Nhẹ, nhanh, chạy trên Docker |
| Dev Workflow | Skaffold | Watch code → build → deploy tự động |
| Infra Charts | Helm | Install Kafka, PostgreSQL, Redis, MongoDB |
| Port Forward | kubectl port-forward | Access services từ localhost |

---

## 4.4 Observability Stack

### Three Pillars of Observability

```mermaid
graph TD
    subgraph Metrics ["Metrics (What is happening?)"]
        P["Prometheus"] --> G["Grafana Dashboards"]
    end

    subgraph Logs ["Logs (Why is it happening?)"]
        PT["Promtail"] --> L["Loki"]
        L --> G
    end

    subgraph Traces ["Traces (Where is the bottleneck?)"]
        OT["OpenTelemetry SDK in each service"] --> J["Jaeger"]
    end

    subgraph Alerting
        P --> AM["Alertmanager"]
        AM --> SL["Slack/PagerDuty"]
    end
```

### Metrics (Prometheus + Grafana)

Mỗi service PHẢI expose endpoint `GET /metrics` (Prometheus format):

| Metric Category | Ví dụ Metrics | Nguồn |
|----------------|---------------|-------|
| **RED Metrics** | `http_requests_total`, `http_request_duration_seconds`, `http_errors_total` | Kong Gateway |
| **USE Metrics** | `process_cpu_seconds_total`, `jvm_memory_used_bytes` | Spring Actuator, Go runtime |
| **Business Metrics** | `orders_created_total`, `orders_delivered_total`, `payment_failures_total` | Custom counters in each service |
| **Kafka Metrics** | `kafka_consumer_lag`, `kafka_messages_consumed_total` | Kafka Exporter |

**Grafana Dashboards (Pre-built):**
1. **System Overview:** Request rate, error rate, latency (P50/P95/P99) toàn hệ thống.
2. **Per-Service Dashboard:** CPU, Memory, Pod count, request breakdown.
3. **Kafka Dashboard:** Consumer lag, throughput, partition distribution.
4. **Business Dashboard:** Orders/minute, revenue, avg delivery time.

### Logging (Promtail + Loki)

**Log Format (Structured JSON - bắt buộc tất cả services):**

```json
{
  "timestamp": "2026-04-06T10:00:00Z",
  "level": "INFO",
  "service": "order-service",
  "trace_id": "abc123def456",
  "span_id": "span789",
  "message": "Order created successfully",
  "order_id": "ord-uuid-123",
  "customer_id": "usr-uuid-456"
}
```

> [!IMPORTANT]
> **trace_id** phải được inject vào log của MỌI service. Khi debug, search `trace_id` trên Loki sẽ hiện log từ TẤT CẢ services mà request đó đi qua.

### Distributed Tracing (OpenTelemetry + Jaeger)

**Luồng Trace:** Một request từ Customer đặt hàng sẽ tạo 1 Trace gồm nhiều Spans:

```
Trace: abc123def456
├── Span 1: Kong Gateway (2ms) - Route to Order Service
├── Span 2: Order Service (15ms) - Validate & Save
│   ├── Span 2.1: gRPC call to Restaurant Service (5ms) - Get prices
│   └── Span 2.2: PostgreSQL INSERT (3ms)
├── Span 3: Kafka Publish (2ms) - OrderCreated
├── Span 4: Payment Service (200ms) - Process payment
│   └── Span 4.1: External Stripe API call (180ms)
└── Span 5: Notification Service (5ms) - Push to customer
```

---

## 4.5 Security Architecture

### Authentication & Authorization Flow

```mermaid
sequenceDiagram
    participant C as Client App
    participant K as Kong Gateway
    participant US as User Service
    participant MS as Any Microservice

    C->>K: POST /api/v1/auth/login (email, password)
    K->>US: Forward login request
    US->>US: Validate credentials
    US-->>C: JWT Access Token (15min) + Refresh Token (7days)

    C->>K: GET /api/v1/orders (Authorization: Bearer {JWT})
    K->>K: Kong JWT Plugin validates token signature
    K->>K: Extract claims (user_id, role)
    K->>MS: Forward with X-User-Id, X-User-Role headers
    MS->>MS: Check role-based access
    MS-->>C: Response
```

### JWT Token Structure

```json
{
  "sub": "usr-uuid-456",
  "email": "customer@example.com",
  "role": "CUSTOMER",
  "iat": 1712400000,
  "exp": 1712400900
}
```

### Security Checklist

| Category | Measure | Implementation |
|----------|---------|----------------|
| **Transport** | TLS everywhere | Kong terminates TLS, internal mTLS via Service Mesh |
| **Authentication** | JWT validation at gateway | Kong JWT plugin |
| **Authorization** | Role-based access control | Application-level check on X-User-Role header |
| **Secrets** | No secrets in Git | K8s Secrets / External Secrets Operator + HashiCorp Vault |
| **API Security** | Rate limiting | Kong rate-limiting plugin (100 req/min per user) |
| **Image Security** | CVE scanning | Trivy in CI pipeline |
| **Network** | Namespace isolation | K8s NetworkPolicy (services can only reach their own DB) |
| **Data** | Encryption at rest | PostgreSQL + MongoDB encryption enabled |

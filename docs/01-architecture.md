# Phần 1: Kiến trúc Tổng thể (High-Level Architecture)

## 1.1 Nguyên tắc Thiết kế (Design Principles)

| # | Nguyên tắc | Mô tả |
|---|-----------|-------|
| P1 | Database-per-Service | Mỗi service sở hữu DB riêng. Không service nào được truy cập trực tiếp DB của service khác. |
| P2 | Smart Endpoints, Dumb Pipes | Logic nằm trong service, message broker chỉ vận chuyển event. |
| P3 | Design for Failure | Mọi remote call đều có thể fail. Áp dụng Circuit Breaker, Retry, Timeout, Dead Letter Queue. |
| P4 | Eventual Consistency | Chấp nhận dữ liệu không đồng bộ tức thì giữa các service, đảm bảo nhất quán cuối cùng qua Saga. |
| P5 | API First | Định nghĩa API Contract (OpenAPI/Protobuf) trước khi code. |
| P6 | Observability by Default | Mọi service phải export Metrics, Structured Logs, và Distributed Traces ngay từ đầu. |
| P7 | Infrastructure as Code | Mọi cấu hình hạ tầng phải ở dạng code (Helm, Terraform, K8s YAML) trong Git. |
| P8 | Zero-Trust Networking | Service-to-service communication phải được mã hóa (mTLS). Không tin bất kỳ request nội bộ nào mặc định. |

## 1.2 Sơ đồ Kiến trúc Tổng thể (C4 - Level 1: System Context)

```mermaid
graph TD
    subgraph Clients
        CUS["Customer App (Web/Mobile)"]
        RES["Restaurant Portal (Web)"]
        DRV["Driver App (Mobile)"]
        ADM["Admin Dashboard (Web)"]
    end

    subgraph Platform ["Food Delivery Platform"]
        GW["Kong API Gateway"]
    end

    subgraph External
        PAY_EXT["Payment Provider (Stripe/VNPay)"]
        SMS_EXT["SMS/Email Provider"]
        MAP_EXT["Maps API (Google Maps)"]
    end

    CUS -->|REST/WSS| GW
    RES -->|REST| GW
    DRV -->|REST/WSS| GW
    ADM -->|REST| GW

    GW --> PAY_EXT
    GW --> SMS_EXT
    GW --> MAP_EXT
```

## 1.3 Sơ đồ Kiến trúc Nội bộ (C4 - Level 2: Container)

```mermaid
graph TD
    subgraph Ingress
        GW["Kong API Gateway (K8s Ingress)"]
    end

    subgraph Services ["Microservices"]
        US["User Service (Java)"]
        RS["Restaurant Service (Java)"]
        OS["Order Service (Java)"]
        PS["Payment Service (Java)"]
        DS["Dispatch Service (Go)"]
        NS["Notification Service (Node.js)"]
    end

    subgraph Databases
        PG_U[("PostgreSQL - Users")]
        PG_O[("PostgreSQL - Orders")]
        PG_P[("PostgreSQL - Payments")]
        MG_R[("MongoDB - Restaurants")]
        RD[("Redis - Geo & Cache")]
    end

    subgraph EventBus ["Event Bus"]
        KFK{"Apache Kafka"}
    end

    subgraph Observability
        PROM(("Prometheus"))
        GRAF(("Grafana"))
        LOKI(("Loki"))
        JAEG(("Jaeger"))
    end

    GW --> US & RS & OS & PS & DS & NS

    OS -.->|gRPC| RS
    OS -.->|gRPC| US
    DS -.->|gRPC| OS

    US --> PG_U
    OS --> PG_O
    PS --> PG_P
    RS --> MG_R
    DS --> RD

    OS -->|Publish| KFK
    PS -->|Publish| KFK
    RS -->|Publish| KFK
    DS -->|Publish| KFK
    KFK -->|Subscribe| OS & PS & RS & DS & NS
```

## 1.4 Communication Patterns

### Synchronous (Request-Response)
- **Client-to-Gateway:** REST over HTTPS (JSON). Dùng cho mọi thao tác user-facing (đặt hàng, xem menu...).
- **Service-to-Service (Query):** gRPC over HTTP/2. Dùng khi Service A cần query data từ Service B ngay lập tức (VD: Order Service gọi Restaurant Service lấy giá món).

### Asynchronous (Event-Driven)
- **Service-to-Service (State Change):** Kafka Events. Dùng khi một sự kiện xảy ra và các service khác cần phản ứng (VD: `OrderCreated` → Payment xử lý thanh toán).

### Real-time (Push to Client)
- **Server-Sent Events (SSE):** Dùng cho Customer App theo dõi trạng thái đơn hàng (unidirectional, đơn giản hơn WebSocket).
- **WebSocket:** Dùng cho Driver App gửi GPS coordinates liên tục lên Dispatch Service (bidirectional).

| Pattern | Protocol | Use Case | Latency |
|---------|----------|----------|---------|
| REST | HTTPS | Client API calls | ~50-200ms |
| gRPC | HTTP/2 | Internal service queries | ~5-20ms |
| Kafka | TCP | Async events between services | ~10-100ms |
| SSE | HTTPS | Order status push to customer | ~50ms |
| WebSocket | WSS | Driver GPS stream | ~10ms |

## 1.5 API Gateway (Kong) - Chi tiết

Kong đóng vai trò là **Single Entry Point** của toàn hệ thống:

| Chức năng | Kong Plugin | Mô tả |
|-----------|------------|-------|
| Authentication | jwt, oauth2 | Validate JWT token tập trung, không cần mỗi service tự verify |
| Rate Limiting | rate-limiting | Giới hạn request/phút theo user hoặc IP |
| Request Routing | Ingress Rules | Route `/api/v1/orders/*` -> Order Service |
| CORS | cors | Cho phép cross-origin từ Client apps |
| Logging | file-log, tcp-log | Access log tập trung |
| Metrics | prometheus | Export request metrics cho Prometheus scrape |
| Tracing | opentelemetry | Inject TraceID vào mọi request đi qua |
| Circuit Breaker | request-termination | Ngắt request khi downstream service down |

### Routing Table

```
/api/v1/auth/**        → User Service
/api/v1/users/**       → User Service
/api/v1/restaurants/** → Restaurant Service
/api/v1/orders/**      → Order Service
/api/v1/payments/**    → Payment Service
/api/v1/delivery/**    → Dispatch Service
/ws/tracking/**        → Notification Service (WebSocket Upgrade)
/sse/orders/**         → Notification Service (SSE)
```

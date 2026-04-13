# Phần 3: Event-Driven Architecture & Saga Pattern

## 3.1 Kafka Topics & Event Schema

### Topic Registry

| Topic Name | Partitions | Retention | Producer | Consumers |
|------------|-----------|-----------|----------|-----------|
| `order-events` | 6 | 7 days | Order Service | Payment, Notification |
| `payment-events` | 6 | 7 days | Payment Service | Order, Restaurant, Notification |
| `restaurant-events` | 6 | 7 days | Restaurant Service | Order, Dispatch, Notification |
| `delivery-events` | 6 | 7 days | Dispatch Service | Order, Notification |
| `notification-events` | 3 | 3 days | Notification Service | (External SMS/Email workers) |

### Event Envelope (Standard Format)

Mọi event đều tuân theo cấu trúc CloudEvents:

```json
{
  "id": "evt-uuid-001",
  "source": "order-service",
  "type": "OrderCreated",
  "time": "2026-04-06T10:00:00Z",
  "datacontenttype": "application/json",
  "data": {
    "order_id": "ord-uuid-123",
    "customer_id": "usr-uuid-456",
    "restaurant_id": "rst-uuid-789",
    "total_amount": 120000,
    "items": [
      { "item_id": "item-001", "name": "Phở Bò Tái", "qty": 2, "price": 55000 }
    ]
  }
}
```

### Event Catalog

| Event Type | Topic | Payload chính | Trigger |
|-----------|-------|---------------|---------|
| `OrderCreated` | order-events | order_id, customer_id, restaurant_id, total, items | Customer đặt hàng |
| `OrderCancelled` | order-events | order_id, reason, cancelled_by | Customer/System hủy đơn |
| `PaymentProcessing` | payment-events | order_id, payment_id | Payment bắt đầu xử lý |
| `PaymentSuccess` | payment-events | order_id, payment_id, transaction_id | Thanh toán thành công |
| `PaymentFailed` | payment-events | order_id, payment_id, failure_reason | Thanh toán thất bại |
| `OrderAccepted` | restaurant-events | order_id, restaurant_id, estimated_prep_time | Nhà hàng xác nhận |
| `OrderRejected` | restaurant-events | order_id, restaurant_id, reason | Nhà hàng từ chối |
| `OrderReadyForPickup` | restaurant-events | order_id, restaurant_id | Món đã sẵn sàng |
| `DriverAssigned` | delivery-events | order_id, driver_id, driver_name, driver_phone, eta | Tài xế được gán |
| `DriverPickedUp` | delivery-events | order_id, driver_id | Tài xế lấy hàng |
| `OrderDelivered` | delivery-events | order_id, driver_id, delivered_at | Giao thành công |
| `DispatchFailed` | delivery-events | order_id, reason | Không tìm được tài xế |

---

## 3.2 Saga Pattern: Order Fulfillment (Choreography-based)

### Happy Path Sequence

```mermaid
sequenceDiagram
    participant C as Customer
    participant GW as Kong Gateway
    participant OS as Order Service
    participant KFK as Kafka
    participant PS as Payment Service
    participant RS as Restaurant Service
    participant DS as Dispatch Service
    participant NS as Notification Service

    C->>GW: POST /api/v1/orders
    GW->>OS: Route request
    OS->>OS: Validate items & prices (gRPC to Restaurant)
    OS->>OS: Save order (status=CREATED)
    OS->>OS: Write to outbox_events table
    Note over OS: Outbox Relay polls & publishes
    OS->>KFK: Publish OrderCreated
    OS-->>C: 201 Created (order_id)

    KFK-->>PS: Consume OrderCreated
    PS->>PS: Charge customer payment method
    PS->>KFK: Publish PaymentSuccess
    KFK-->>NS: Push "Thanh toán OK" to Customer

    KFK-->>OS: Consume PaymentSuccess
    OS->>OS: Update status=PAID

    KFK-->>RS: Consume PaymentSuccess
    RS->>RS: Notify restaurant dashboard
    RS->>KFK: Publish OrderAccepted
    KFK-->>NS: Push "Nhà hàng đã nhận" to Customer

    RS->>RS: Kitchen prepares food
    RS->>KFK: Publish OrderReadyForPickup

    KFK-->>DS: Consume OrderReadyForPickup
    DS->>DS: GEORADIUS query Redis
    DS->>DS: Assign nearest driver
    DS->>KFK: Publish DriverAssigned
    KFK-->>NS: Push driver info to Customer
    KFK-->>NS: Push order details to Driver

    KFK-->>OS: Consume DriverAssigned
    OS->>OS: Update status=DRIVER_ASSIGNED
```

### Failure Path: Payment Failed (Compensating Transaction)

```mermaid
sequenceDiagram
    participant OS as Order Service
    participant KFK as Kafka
    participant PS as Payment Service
    participant NS as Notification Service

    Note over OS: Order status=CREATED, OrderCreated published

    KFK-->>PS: Consume OrderCreated
    PS->>PS: Charge fails (insufficient funds)
    PS->>KFK: Publish PaymentFailed (reason)

    KFK-->>OS: Consume PaymentFailed
    OS->>OS: Update status=CANCELLED
    OS->>OS: Release any reserved resources
    OS->>KFK: Publish OrderCancelled

    KFK-->>NS: Consume OrderCancelled
    NS->>NS: Push "Thanh toán thất bại, đơn đã hủy" to Customer
```

### Failure Path: Restaurant Rejects Order

```mermaid
sequenceDiagram
    participant OS as Order Service
    participant KFK as Kafka
    participant PS as Payment Service
    participant RS as Restaurant Service
    participant NS as Notification Service

    Note over OS: Order status=PAID

    KFK-->>RS: Consume PaymentSuccess
    RS->>RS: Restaurant owner rejects (out of stock)
    RS->>KFK: Publish OrderRejected (reason)

    KFK-->>OS: Consume OrderRejected
    OS->>OS: Update status=CANCELLED

    KFK-->>PS: Consume OrderRejected
    PS->>PS: Initiate refund (compensating transaction)
    PS->>KFK: Publish PaymentRefunded

    KFK-->>NS: Push "Nhà hàng từ chối, tiền đã hoàn" to Customer
```

### Failure Path: No Driver Available

```mermaid
sequenceDiagram
    participant DS as Dispatch Service
    participant KFK as Kafka
    participant OS as Order Service
    participant PS as Payment Service
    participant NS as Notification Service

    Note over DS: Retry matching 5 times, all failed

    DS->>KFK: Publish DispatchFailed

    KFK-->>OS: Consume DispatchFailed
    OS->>OS: Update status=CANCELLED

    KFK-->>PS: Consume DispatchFailed
    PS->>PS: Initiate refund

    KFK-->>NS: Push "Không tìm được tài xế, đã hoàn tiền" to Customer
```

---

## 3.3 Transactional Outbox Pattern

> [!IMPORTANT]
> Đảm bảo Atomicity giữa việc lưu DB và publish Kafka event. Nếu service crash sau khi lưu DB nhưng trước khi publish Kafka → event sẽ bị mất. Outbox Pattern giải quyết vấn đề này.

```mermaid
graph LR
    subgraph OrderService ["Order Service (Single Transaction)"]
        A["1. Save Order to orders table"] --> B["2. Write event to outbox_events table"]
    end

    subgraph OutboxRelay ["Outbox Relay (Background Worker)"]
        C["3. Poll outbox_events WHERE published=false"]
        C --> D["4. Publish to Kafka"]
        D --> E["5. Mark published=true"]
    end

    B -.-> C
```

**Luồng hoạt động:**
1. Order Service nhận request tạo đơn.
2. Trong **cùng một DB transaction**: INSERT vào `orders` + INSERT vào `outbox_events`.
3. Background worker (hoặc Debezium CDC) poll bảng `outbox_events`.
4. Publish event lên Kafka.
5. Đánh dấu `published=true`.

## 3.4 Error Handling & Resilience

| Pattern | Áp dụng tại | Mô tả |
|---------|------------|-------|
| **Idempotent Consumer** | Tất cả Kafka consumers | Lưu `event_id` đã xử lý, skip nếu trùng |
| **Dead Letter Queue** | Kafka | Event fail sau N retries → chuyển vào DLQ topic để xử lý thủ công |
| **Circuit Breaker** | gRPC calls | Dùng Resilience4j (Java) / go-kit (Go) ngắt call khi downstream fail |
| **Retry with Backoff** | Kafka consumer, gRPC | Exponential backoff: 1s, 2s, 4s, 8s... max 5 retries |
| **Timeout** | Mọi remote call | gRPC: 3s, Kafka publish: 5s, External payment API: 10s |
| **Graceful Degradation** | Dispatch Service | Không tìm được tài xế → thông báo thay vì crash |

# Phần 2: Domain & Microservices - Đặc tả Chi tiết

## 2.1 DDD Bounded Contexts

```mermaid
graph LR
    subgraph Identity ["Identity Context"]
        US_BC["User Service"]
    end
    subgraph Catalog ["Catalog Context"]
        RS_BC["Restaurant Service"]
    end
    subgraph Ordering ["Ordering Context"]
        OS_BC["Order Service"]
    end
    subgraph Billing ["Billing Context"]
        PS_BC["Payment Service"]
    end
    subgraph Fulfillment ["Fulfillment Context"]
        DS_BC["Dispatch Service"]
    end
    subgraph Comms ["Communication Context"]
        NS_BC["Notification Service"]
    end

    OS_BC -.->|gRPC Query| RS_BC
    OS_BC -.->|gRPC Query| US_BC
    DS_BC -.->|gRPC Query| OS_BC
    OS_BC ==>|Kafka Event| PS_BC
    PS_BC ==>|Kafka Event| RS_BC
    RS_BC ==>|Kafka Event| DS_BC
    DS_BC ==>|Kafka Event| NS_BC
    OS_BC ==>|Kafka Event| NS_BC
```

---

## 2.2 User / Identity Service

- **Tech:** Java (Spring Boot) + PostgreSQL
- **Responsibility:** Authentication, Authorization (RBAC), User Profile Management

### Database Schema

```sql
-- users table
CREATE TABLE users (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    email VARCHAR(255) UNIQUE NOT NULL,
    password_hash VARCHAR(255) NOT NULL,
    full_name VARCHAR(255) NOT NULL,
    phone VARCHAR(20),
    role VARCHAR(20) NOT NULL CHECK (role IN ('CUSTOMER','DRIVER','RESTAURANT_OWNER','ADMIN')),
    is_active BOOLEAN DEFAULT true,
    created_at TIMESTAMP DEFAULT NOW(),
    updated_at TIMESTAMP DEFAULT NOW()
);

-- addresses table (customer delivery addresses)
CREATE TABLE addresses (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id UUID REFERENCES users(id),
    label VARCHAR(50),  -- 'Home', 'Work'
    address_line VARCHAR(500) NOT NULL,
    lat DOUBLE PRECISION NOT NULL,
    lng DOUBLE PRECISION NOT NULL,
    is_default BOOLEAN DEFAULT false
);

-- driver_profiles table
CREATE TABLE driver_profiles (
    user_id UUID PRIMARY KEY REFERENCES users(id),
    vehicle_type VARCHAR(20),  -- 'BIKE', 'CAR'
    license_plate VARCHAR(20),
    is_verified BOOLEAN DEFAULT false,
    avg_rating DECIMAL(2,1) DEFAULT 5.0
);
```

### REST API Endpoints

| Method | Endpoint | Auth | Mô tả |
|--------|----------|------|--------|
| POST | `/api/v1/auth/register` | Public | Đăng ký tài khoản mới |
| POST | `/api/v1/auth/login` | Public | Đăng nhập, trả về JWT Access + Refresh token |
| POST | `/api/v1/auth/refresh` | Public | Refresh JWT token |
| GET | `/api/v1/users/me` | Bearer | Lấy profile hiện tại |
| PUT | `/api/v1/users/me` | Bearer | Cập nhật profile |
| GET | `/api/v1/users/me/addresses` | Bearer | Danh sách địa chỉ giao hàng |
| POST | `/api/v1/users/me/addresses` | Bearer | Thêm địa chỉ mới |

### gRPC Service (Internal)

```protobuf
service UserService {
  rpc GetUserById(GetUserRequest) returns (UserResponse);
  rpc ValidateToken(TokenRequest) returns (TokenResponse);
}
```

---

## 2.3 Restaurant & Catalog Service

- **Tech:** Java (Spring Boot) + MongoDB
- **Responsibility:** Restaurant listing, Menu management, Search

### MongoDB Document Schema

```json
{
  "_id": "ObjectId",
  "name": "Phở Hà Nội",
  "owner_id": "uuid-ref",
  "description": "Phở truyền thống...",
  "address": {
    "line": "123 Nguyễn Huệ, Q1, HCM",
    "lat": 10.773,
    "lng": 106.702
  },
  "cuisine_type": ["VIETNAMESE", "NOODLES"],
  "is_active": true,
  "operating_hours": {
    "mon": { "open": "07:00", "close": "22:00" },
    "tue": { "open": "07:00", "close": "22:00" }
  },
  "avg_rating": 4.5,
  "total_reviews": 128,
  "menu": {
    "categories": [
      {
        "name": "Phở",
        "items": [
          {
            "id": "item-001",
            "name": "Phở Bò Tái",
            "description": "Phở bò tái nạm gầu",
            "price": 55000,
            "image_url": "/images/pho-bo.jpg",
            "is_available": true,
            "options": [
              { "name": "Size", "choices": [
                { "label": "Nhỏ", "price_modifier": 0 },
                { "label": "Lớn", "price_modifier": 15000 }
              ]},
              { "name": "Thêm", "choices": [
                { "label": "Trứng", "price_modifier": 5000 },
                { "label": "Giò", "price_modifier": 10000 }
              ]}
            ]
          }
        ]
      }
    ]
  }
}
```

### REST API Endpoints

| Method | Endpoint | Auth | Mô tả |
|--------|----------|------|--------|
| GET | `/api/v1/restaurants` | Public | List/Search restaurants (filter: location, cuisine) |
| GET | `/api/v1/restaurants/{id}` | Public | Chi tiết nhà hàng |
| GET | `/api/v1/restaurants/{id}/menu` | Public | Menu đầy đủ |
| POST | `/api/v1/restaurants` | Owner | Tạo nhà hàng mới |
| PUT | `/api/v1/restaurants/{id}/menu` | Owner | Cập nhật menu |
| PATCH | `/api/v1/restaurants/{id}/status` | Owner | Đóng/mở nhà hàng |

---

## 2.4 Order Service (Core Business)

- **Tech:** Java (Spring Boot) + PostgreSQL
- **Responsibility:** Order lifecycle management, State Machine, Saga coordination

### Order State Machine

```mermaid
stateDiagram-v2
    [*] --> CREATED: Customer places order
    CREATED --> PAYMENT_PENDING: Submit to payment
    PAYMENT_PENDING --> PAID: Payment success
    PAYMENT_PENDING --> CANCELLED: Payment failed
    PAID --> RESTAURANT_ACCEPTED: Restaurant confirms
    PAID --> CANCELLED: Restaurant rejects
    RESTAURANT_ACCEPTED --> PREPARING: Kitchen starts
    PREPARING --> READY_FOR_PICKUP: Food ready
    READY_FOR_PICKUP --> DRIVER_ASSIGNED: Driver matched
    DRIVER_ASSIGNED --> PICKED_UP: Driver picks up
    PICKED_UP --> DELIVERED: Driver delivers
    DELIVERED --> [*]
    CANCELLED --> [*]
```

### Database Schema

```sql
CREATE TABLE orders (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    customer_id UUID NOT NULL,
    restaurant_id UUID NOT NULL,
    delivery_address JSONB NOT NULL,  -- snapshot of address
    items JSONB NOT NULL,             -- snapshot of items + prices
    subtotal DECIMAL(12,2) NOT NULL,
    delivery_fee DECIMAL(12,2) NOT NULL,
    total_amount DECIMAL(12,2) NOT NULL,
    status VARCHAR(30) NOT NULL DEFAULT 'CREATED',
    driver_id UUID,
    special_instructions TEXT,
    estimated_delivery_time TIMESTAMP,
    created_at TIMESTAMP DEFAULT NOW(),
    updated_at TIMESTAMP DEFAULT NOW()
);

-- Transactional Outbox Pattern
CREATE TABLE outbox_events (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    aggregate_type VARCHAR(50) NOT NULL,   -- 'Order'
    aggregate_id UUID NOT NULL,            -- order_id
    event_type VARCHAR(50) NOT NULL,       -- 'OrderCreated'
    payload JSONB NOT NULL,
    published BOOLEAN DEFAULT false,
    created_at TIMESTAMP DEFAULT NOW()
);
```

### REST API Endpoints

| Method | Endpoint | Auth | Mô tả |
|--------|----------|------|--------|
| POST | `/api/v1/orders` | Customer | Tạo đơn hàng mới |
| GET | `/api/v1/orders/{id}` | Bearer | Chi tiết đơn hàng |
| GET | `/api/v1/orders` | Bearer | Lịch sử đơn (filter: status, date) |
| PATCH | `/api/v1/orders/{id}/cancel` | Customer | Hủy đơn (chỉ khi CREATED/PAYMENT_PENDING) |
| GET | `/api/v1/restaurants/{id}/orders` | Owner | Đơn hàng của nhà hàng |
| PATCH | `/api/v1/orders/{id}/accept` | Owner | Nhà hàng xác nhận |
| PATCH | `/api/v1/orders/{id}/ready` | Owner | Món đã sẵn sàng |

---

## 2.5 Payment Service

- **Tech:** Java (Spring Boot) + PostgreSQL
- **Responsibility:** Payment processing, Refund, Transaction history

### Database Schema

```sql
CREATE TABLE payments (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    order_id UUID NOT NULL UNIQUE,
    customer_id UUID NOT NULL,
    amount DECIMAL(12,2) NOT NULL,
    currency VARCHAR(3) DEFAULT 'VND',
    method VARCHAR(20) NOT NULL,  -- 'CREDIT_CARD', 'WALLET', 'COD'
    status VARCHAR(20) NOT NULL DEFAULT 'PENDING',
    -- status: PENDING, PROCESSING, SUCCESS, FAILED, REFUNDED
    provider_transaction_id VARCHAR(255),
    failure_reason TEXT,
    created_at TIMESTAMP DEFAULT NOW(),
    updated_at TIMESTAMP DEFAULT NOW()
);

CREATE TABLE refunds (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    payment_id UUID REFERENCES payments(id),
    amount DECIMAL(12,2) NOT NULL,
    reason TEXT,
    status VARCHAR(20) DEFAULT 'PENDING',
    created_at TIMESTAMP DEFAULT NOW()
);
```

### REST API Endpoints

| Method | Endpoint | Auth | Mô tả |
|--------|----------|------|--------|
| POST | `/api/v1/payments` | Internal/Saga | Khởi tạo thanh toán cho order |
| GET | `/api/v1/payments/{orderId}` | Bearer | Trạng thái thanh toán |
| POST | `/api/v1/payments/{id}/refund` | Admin | Hoàn tiền |

---

## 2.6 Dispatch Service (Real-time)

- **Tech:** Go + Redis (Geospatial)
- **Responsibility:** Driver location tracking, Driver matching, ETA calculation

### Redis Data Structures

```
# Geospatial Index - Driver locations
GEOADD active_drivers {lng} {lat} {driver_id}

# Driver availability hash
HSET driver:{driver_id} status "AVAILABLE" last_seen "2026-..."

# Order-Driver assignment
SET dispatch:order:{order_id} {driver_id} EX 3600
```

### Matching Algorithm (Pseudocode)

```
1. Receive "OrderReadyForPickup" event from Kafka
2. Get restaurant coordinates from event payload
3. GEORADIUS active_drivers {lng} {lat} 3 km ASC COUNT 10
4. Filter: only drivers where HGET driver:{id} status == "AVAILABLE"
5. Select nearest available driver
6. HSET driver:{id} status "ASSIGNED"
7. Publish "DriverAssigned" event to Kafka
8. If no driver found → retry after 30s (max 5 retries)
9. If all retries exhausted → Publish "DispatchFailed" event
```

### Endpoints

| Method | Endpoint | Auth | Mô tả |
|--------|----------|------|--------|
| WebSocket | `/ws/driver/location` | Driver JWT | Stream GPS coordinates (5s interval) |
| GET | `/api/v1/delivery/{orderId}` | Bearer | Trạng thái giao hàng + vị trí tài xế |
| PATCH | `/api/v1/delivery/{orderId}/pickup` | Driver | Xác nhận đã lấy hàng |
| PATCH | `/api/v1/delivery/{orderId}/deliver` | Driver | Xác nhận đã giao |

---

## 2.7 Notification Service

- **Tech:** Node.js + Kafka Consumer + SSE/WebSocket
- **Responsibility:** Real-time push, Email/SMS notifications

### Event Subscriptions (Kafka Consumer Group)

| Topic | Event | Action |
|-------|-------|--------|
| `order-events` | OrderCreated | Push "Đơn hàng đang được xử lý" to Customer |
| `payment-events` | PaymentSuccess | Push "Thanh toán thành công" to Customer |
| `restaurant-events` | OrderAccepted | Push "Nhà hàng đã nhận đơn" to Customer |
| `delivery-events` | DriverAssigned | Push "Tài xế đang đến lấy hàng" + driver info to Customer |
| `delivery-events` | OrderDelivered | Push "Đã giao thành công" + prompt rating to Customer |
| `delivery-events` | DriverAssigned | Push order details to assigned Driver |

### SSE Endpoint (Customer Tracking)

```
GET /sse/orders/{orderId}/status
→ Content-Type: text/event-stream

data: {"status":"PAID","message":"Thanh toán thành công","timestamp":"..."}
data: {"status":"PREPARING","message":"Nhà hàng đang chuẩn bị","timestamp":"..."}
data: {"status":"DRIVER_ASSIGNED","driver":{"name":"Minh","phone":"0901...","lat":10.77,"lng":106.70}}
```

# Dispatch Service (Go)

> **Status:** Placeholder - Chưa triển khai

## Thông tin

- **Tech:** Go + Redis (Geospatial)
- **Port:** 8085
- **Responsibility:** Driver location tracking, Driver matching, ETA calculation

## Redis Data Structures

```
# Geospatial Index - Driver locations
GEOADD active_drivers {lng} {lat} {driver_id}

# Driver availability hash
HSET driver:{driver_id} status "AVAILABLE" last_seen "2026-..."

# Order-Driver assignment
SET dispatch:order:{order_id} {driver_id} EX 3600
```

## Matching Algorithm

1. Receive "OrderReadyForPickup" event from Kafka
2. Get restaurant coordinates from event payload
3. GEORADIUS active_drivers {lng} {lat} 3 km ASC COUNT 10
4. Filter: only drivers where HGET driver:{id} status == "AVAILABLE"
5. Select nearest available driver
6. HSET driver:{id} status "ASSIGNED"
7. Publish "DriverAssigned" event to Kafka
8. If no driver found → retry after 30s (max 5 retries)
9. If all retries exhausted → Publish "DispatchFailed" event

## API Endpoints

| Method | Endpoint | Auth | Mô tả |
|--------|----------|------|--------|
| WebSocket | `/ws/driver/location` | Driver JWT | Stream GPS coordinates (5s interval) |
| GET | `/api/v1/delivery/{orderId}` | Bearer | Trạng thái giao hàng + vị trí tài xế |
| PATCH | `/api/v1/delivery/{orderId}/pickup` | Driver | Xác nhận đã lấy hàng |
| PATCH | `/api/v1/delivery/{orderId}/deliver` | Driver | Xác nhận đã giao |

## Project Structure (Planned)

```
dispatch-service/
├── Dockerfile
├── go.mod
├── go.sum
├── cmd/
│   └── server/
│       └── main.go
└── internal/
    ├── handler/          # HTTP/WebSocket handlers
    ├── service/          # Business logic (matching algorithm)
    ├── repository/       # Redis operations
    ├── kafka/            # Kafka consumer/producer
    ├── grpc/             # gRPC client to Order Service
    └── config/
```

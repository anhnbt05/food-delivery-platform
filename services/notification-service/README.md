# Notification Service (Node.js)

> **Status:** Placeholder - Chưa triển khai

## Thông tin

- **Tech:** Node.js (TypeScript) + Kafka Consumer + SSE/WebSocket
- **Port:** 3001
- **Responsibility:** Real-time push, Email/SMS notifications

## Event Subscriptions (Kafka Consumer Group)

| Topic | Event | Action |
|-------|-------|--------|
| `order-events` | OrderCreated | Push "Đơn hàng đang được xử lý" to Customer |
| `payment-events` | PaymentSuccess | Push "Thanh toán thành công" to Customer |
| `restaurant-events` | OrderAccepted | Push "Nhà hàng đã nhận đơn" to Customer |
| `delivery-events` | DriverAssigned | Push "Tài xế đang đến lấy hàng" + driver info to Customer |
| `delivery-events` | OrderDelivered | Push "Đã giao thành công" + prompt rating to Customer |
| `delivery-events` | DriverAssigned | Push order details to assigned Driver |

## SSE Endpoint (Customer Tracking)

```
GET /sse/orders/{orderId}/status
→ Content-Type: text/event-stream

data: {"status":"PAID","message":"Thanh toán thành công","timestamp":"..."}
data: {"status":"PREPARING","message":"Nhà hàng đang chuẩn bị","timestamp":"..."}
data: {"status":"DRIVER_ASSIGNED","driver":{"name":"Minh","phone":"0901...","lat":10.77,"lng":106.70}}
```

## Project Structure (Planned)

```
notification-service/
├── Dockerfile
├── package.json
├── tsconfig.json
└── src/
    ├── index.ts
    ├── kafka/              # Kafka consumers
    ├── sse/                # SSE endpoint handlers
    ├── websocket/          # WebSocket handlers
    └── config/
```

package com.fooddelivery.order.controller;

import com.fooddelivery.order.dto.request.CreateOrderRequest;
import com.fooddelivery.order.model.Order;
import com.fooddelivery.order.service.OrderService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/orders")
@RequiredArgsConstructor
public class OrderController {

    private final OrderService orderService;

    @PostMapping
    public ResponseEntity<Order> createOrder(
            @RequestHeader("X-User-Id") UUID customerId,
            @Valid @RequestBody CreateOrderRequest request) {
        Order order = orderService.createOrder(customerId, request);
        return ResponseEntity.status(HttpStatus.CREATED).body(order);
    }

    @GetMapping("/{id}")
    public ResponseEntity<Order> getOrder(@PathVariable UUID id) {
        return ResponseEntity.ok(orderService.getOrderById(id));
    }

    @GetMapping
    public ResponseEntity<List<Order>> getMyOrders(
            @RequestHeader("X-User-Id") UUID customerId) {
        return ResponseEntity.ok(orderService.getOrdersByCustomer(customerId));
    }

    @PatchMapping("/{id}/cancel")
    public ResponseEntity<Order> cancelOrder(@PathVariable UUID id) {
        return ResponseEntity.ok(orderService.cancelOrder(id));
    }

    @PatchMapping("/{id}/accept")
    public ResponseEntity<Order> acceptOrder(@PathVariable UUID id) {
        return ResponseEntity.ok(orderService.updateStatus(id,
                com.fooddelivery.order.enums.OrderStatus.RESTAURANT_ACCEPTED));
    }

    @PatchMapping("/{id}/ready")
    public ResponseEntity<Order> markReady(@PathVariable UUID id) {
        return ResponseEntity.ok(orderService.updateStatus(id,
                com.fooddelivery.order.enums.OrderStatus.READY_FOR_PICKUP));
    }
}

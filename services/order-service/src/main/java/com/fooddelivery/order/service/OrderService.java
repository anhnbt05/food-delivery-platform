package com.fooddelivery.order.service;

import com.fooddelivery.order.dto.request.CreateOrderRequest;
import com.fooddelivery.order.enums.OrderStatus;
import com.fooddelivery.order.model.Order;
import com.fooddelivery.order.model.OutboxEvent;
import com.fooddelivery.order.repository.OrderRepository;
import com.fooddelivery.order.repository.OutboxEventRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class OrderService {

    private final OrderRepository orderRepository;
    private final OutboxEventRepository outboxEventRepository;

    @Transactional
    public Order createOrder(UUID customerId, CreateOrderRequest request) {
        // Calculate totals
        BigDecimal subtotal = request.getItems().stream()
                .map(item -> item.getPrice().multiply(BigDecimal.valueOf(item.getQuantity())))
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal deliveryFee = BigDecimal.valueOf(15000); // Fixed delivery fee
        BigDecimal totalAmount = subtotal.add(deliveryFee);

        // Create order
        Order order = Order.builder()
                .customerId(customerId)
                .restaurantId(request.getRestaurantId())
                .deliveryAddress(request.getDeliveryAddress())
                .items(request.getItems())
                .subtotal(subtotal)
                .deliveryFee(deliveryFee)
                .totalAmount(totalAmount)
                .status(OrderStatus.CREATED)
                .specialInstructions(request.getSpecialInstructions())
                .build();

        order = orderRepository.save(order);

        // Write to outbox (same transaction)
        Map<String, Object> payload = new HashMap<>();
        payload.put("orderId", order.getId().toString());
        payload.put("customerId", customerId.toString());
        payload.put("restaurantId", request.getRestaurantId().toString());
        payload.put("totalAmount", totalAmount);
        payload.put("items", request.getItems());

        OutboxEvent outboxEvent = OutboxEvent.builder()
                .aggregateType("Order")
                .aggregateId(order.getId())
                .eventType("OrderCreated")
                .payload(payload)
                .build();

        outboxEventRepository.save(outboxEvent);

        log.info("Order created: {} with outbox event", order.getId());
        return order;
    }

    public Order getOrderById(UUID orderId) {
        return orderRepository.findById(orderId)
                .orElseThrow(() -> new RuntimeException("Order not found"));
    }

    public List<Order> getOrdersByCustomer(UUID customerId) {
        return orderRepository.findByCustomerId(customerId);
    }

    public List<Order> getOrdersByRestaurant(UUID restaurantId) {
        return orderRepository.findByRestaurantId(restaurantId);
    }

    @Transactional
    public Order cancelOrder(UUID orderId) {
        Order order = getOrderById(orderId);
        if (order.getStatus() != OrderStatus.CREATED && order.getStatus() != OrderStatus.PAYMENT_PENDING) {
            throw new RuntimeException("Order cannot be cancelled in current status: " + order.getStatus());
        }
        order.setStatus(OrderStatus.CANCELLED);
        return orderRepository.save(order);
    }

    @Transactional
    public Order updateStatus(UUID orderId, OrderStatus newStatus) {
        Order order = getOrderById(orderId);
        order.setStatus(newStatus);
        return orderRepository.save(order);
    }
}

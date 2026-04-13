package com.fooddelivery.order.kafka;

import com.fooddelivery.order.enums.OrderStatus;
import com.fooddelivery.order.service.OrderService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.UUID;

/**
 * Order event consumer that handles Saga compensation events.
 * Listens to payment-events, restaurant-events, and delivery-events.
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class OrderEventConsumer {

    private final OrderService orderService;

    @KafkaListener(topics = "payment-events", groupId = "order-service-group")
    public void handlePaymentEvent(Map<String, Object> event) {
        String type = (String) event.get("type");
        String orderId = (String) event.get("orderId");

        switch (type) {
            case "PaymentSuccess" -> {
                log.info("Payment success for order: {} - updating status to PAID", orderId);
                orderService.updateStatus(UUID.fromString(orderId), OrderStatus.PAID);
            }
            case "PaymentFailed" -> {
                log.info("Payment failed for order: {} - cancelling order", orderId);
                orderService.updateStatus(UUID.fromString(orderId), OrderStatus.CANCELLED);
            }
            default -> log.debug("Ignoring payment event type: {}", type);
        }
    }

    @KafkaListener(topics = "restaurant-events", groupId = "order-service-group")
    public void handleRestaurantEvent(Map<String, Object> event) {
        String type = (String) event.get("type");
        String orderId = (String) event.get("orderId");

        switch (type) {
            case "OrderAccepted" -> {
                log.info("Restaurant accepted order: {}", orderId);
                orderService.updateStatus(UUID.fromString(orderId), OrderStatus.RESTAURANT_ACCEPTED);
            }
            case "OrderRejected" -> {
                log.info("Restaurant rejected order: {} - cancelling", orderId);
                orderService.updateStatus(UUID.fromString(orderId), OrderStatus.CANCELLED);
            }
            case "OrderReadyForPickup" -> {
                log.info("Order ready for pickup: {}", orderId);
                orderService.updateStatus(UUID.fromString(orderId), OrderStatus.READY_FOR_PICKUP);
            }
            default -> log.debug("Ignoring restaurant event type: {}", type);
        }
    }

    @KafkaListener(topics = "delivery-events", groupId = "order-service-group")
    public void handleDeliveryEvent(Map<String, Object> event) {
        String type = (String) event.get("type");
        String orderId = (String) event.get("orderId");

        switch (type) {
            case "DriverAssigned" -> {
                log.info("Driver assigned for order: {}", orderId);
                orderService.updateStatus(UUID.fromString(orderId), OrderStatus.DRIVER_ASSIGNED);
            }
            case "DriverPickedUp" -> {
                log.info("Driver picked up order: {}", orderId);
                orderService.updateStatus(UUID.fromString(orderId), OrderStatus.PICKED_UP);
            }
            case "OrderDelivered" -> {
                log.info("Order delivered: {}", orderId);
                orderService.updateStatus(UUID.fromString(orderId), OrderStatus.DELIVERED);
            }
            case "DispatchFailed" -> {
                log.info("Dispatch failed for order: {} - cancelling", orderId);
                orderService.updateStatus(UUID.fromString(orderId), OrderStatus.CANCELLED);
            }
            default -> log.debug("Ignoring delivery event type: {}", type);
        }
    }
}

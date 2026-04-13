package com.fooddelivery.restaurant.kafka;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

import java.util.Map;

@Component
@RequiredArgsConstructor
@Slf4j
public class RestaurantEventProducer {

    private final KafkaTemplate<String, Object> kafkaTemplate;

    private static final String TOPIC = "restaurant-events";

    public void publishOrderAccepted(String orderId, String restaurantId, int estimatedPrepTime) {
        Map<String, Object> event = Map.of(
                "type", "OrderAccepted",
                "orderId", orderId,
                "restaurantId", restaurantId,
                "estimatedPrepTime", estimatedPrepTime
        );
        kafkaTemplate.send(TOPIC, orderId, event);
        log.info("Published OrderAccepted event for order: {}", orderId);
    }

    public void publishOrderRejected(String orderId, String restaurantId, String reason) {
        Map<String, Object> event = Map.of(
                "type", "OrderRejected",
                "orderId", orderId,
                "restaurantId", restaurantId,
                "reason", reason
        );
        kafkaTemplate.send(TOPIC, orderId, event);
        log.info("Published OrderRejected event for order: {}", orderId);
    }

    public void publishOrderReadyForPickup(String orderId, String restaurantId) {
        Map<String, Object> event = Map.of(
                "type", "OrderReadyForPickup",
                "orderId", orderId,
                "restaurantId", restaurantId
        );
        kafkaTemplate.send(TOPIC, orderId, event);
        log.info("Published OrderReadyForPickup event for order: {}", orderId);
    }
}

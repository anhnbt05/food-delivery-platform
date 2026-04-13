package com.fooddelivery.restaurant.kafka;

import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

import java.util.Map;

@Component
@Slf4j
public class RestaurantEventConsumer {

    @KafkaListener(topics = "payment-events", groupId = "restaurant-service-group")
    public void handlePaymentEvent(Map<String, Object> event) {
        String type = (String) event.get("type");

        switch (type) {
            case "PaymentSuccess" -> {
                String orderId = (String) event.get("orderId");
                log.info("Received PaymentSuccess for order: {} - Notifying restaurant dashboard", orderId);
                // TODO: Notify restaurant dashboard about new paid order
            }
            default -> log.debug("Ignoring payment event type: {}", type);
        }
    }
}

package com.fooddelivery.order.outbox;

import com.fooddelivery.order.model.OutboxEvent;
import com.fooddelivery.order.repository.OutboxEventRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * Outbox Relay: Background worker that polls unpublished events
 * and publishes them to Kafka, as described in 03-events-saga.md.
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class OutboxRelay {

    private final OutboxEventRepository outboxEventRepository;
    private final KafkaTemplate<String, Object> kafkaTemplate;

    @Scheduled(fixedDelay = 1000)  // Poll every 1 second
    @Transactional
    public void publishPendingEvents() {
        List<OutboxEvent> events = outboxEventRepository.findByPublishedFalseOrderByCreatedAtAsc();

        for (OutboxEvent event : events) {
            try {
                String topic = resolveTopicForEvent(event.getAggregateType());
                kafkaTemplate.send(topic, event.getAggregateId().toString(), event.getPayload());
                event.setPublished(true);
                outboxEventRepository.save(event);
                log.info("Published outbox event: {} [{}] to topic: {}", event.getEventType(), event.getId(), topic);
            } catch (Exception e) {
                log.error("Failed to publish outbox event: {}", event.getId(), e);
                // Will retry on next poll
                break;
            }
        }
    }

    private String resolveTopicForEvent(String aggregateType) {
        return switch (aggregateType) {
            case "Order" -> "order-events";
            case "Payment" -> "payment-events";
            case "Restaurant" -> "restaurant-events";
            case "Delivery" -> "delivery-events";
            default -> "notification-events";
        };
    }
}

package com.fooddelivery.payment.kafka;

import com.fooddelivery.payment.enums.PaymentStatus;
import com.fooddelivery.payment.model.Payment;
import com.fooddelivery.payment.service.PaymentService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.Map;
import java.util.UUID;

/**
 * Payment Kafka consumer - implements Saga choreography:
 * - Listens to OrderCreated → processes payment
 * - Listens to OrderRejected/DispatchFailed → initiates refund
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class PaymentEventConsumer {

    private final PaymentService paymentService;
    private final KafkaTemplate<String, Object> kafkaTemplate;

    private static final String PAYMENT_TOPIC = "payment-events";

    @KafkaListener(topics = "order-events", groupId = "payment-service-group")
    public void handleOrderEvent(Map<String, Object> event) {
        String type = (String) event.get("type");

        if ("OrderCreated".equals(type)) {
            String orderId = (String) event.get("orderId");
            String customerId = (String) event.get("customerId");
            BigDecimal totalAmount = new BigDecimal(event.get("totalAmount").toString());

            log.info("Received OrderCreated - processing payment for order: {}", orderId);

            Payment payment = paymentService.processPayment(
                    UUID.fromString(orderId),
                    UUID.fromString(customerId),
                    totalAmount
            );

            // Publish result
            if (payment.getStatus() == PaymentStatus.SUCCESS) {
                Map<String, Object> successEvent = Map.of(
                        "type", "PaymentSuccess",
                        "orderId", orderId,
                        "paymentId", payment.getId().toString(),
                        "transactionId", payment.getProviderTransactionId()
                );
                kafkaTemplate.send(PAYMENT_TOPIC, orderId, successEvent);
                log.info("Published PaymentSuccess for order: {}", orderId);
            } else {
                Map<String, Object> failedEvent = Map.of(
                        "type", "PaymentFailed",
                        "orderId", orderId,
                        "paymentId", payment.getId().toString(),
                        "failureReason", payment.getFailureReason() != null ? payment.getFailureReason() : "Unknown"
                );
                kafkaTemplate.send(PAYMENT_TOPIC, orderId, failedEvent);
                log.info("Published PaymentFailed for order: {}", orderId);
            }
        }
    }

    @KafkaListener(topics = "restaurant-events", groupId = "payment-service-group")
    public void handleRestaurantEvent(Map<String, Object> event) {
        String type = (String) event.get("type");

        if ("OrderRejected".equals(type)) {
            String orderId = (String) event.get("orderId");
            log.info("Order rejected by restaurant - initiating refund for order: {}", orderId);

            Payment payment = paymentService.getPaymentByOrderId(UUID.fromString(orderId));
            paymentService.initiateRefund(payment.getId(), "Restaurant rejected order");

            Map<String, Object> refundEvent = Map.of(
                    "type", "PaymentRefunded",
                    "orderId", orderId,
                    "paymentId", payment.getId().toString()
            );
            kafkaTemplate.send(PAYMENT_TOPIC, orderId, refundEvent);
        }
    }

    @KafkaListener(topics = "delivery-events", groupId = "payment-service-group")
    public void handleDeliveryEvent(Map<String, Object> event) {
        String type = (String) event.get("type");

        if ("DispatchFailed".equals(type)) {
            String orderId = (String) event.get("orderId");
            log.info("Dispatch failed - initiating refund for order: {}", orderId);

            Payment payment = paymentService.getPaymentByOrderId(UUID.fromString(orderId));
            paymentService.initiateRefund(payment.getId(), "No driver available");

            Map<String, Object> refundEvent = Map.of(
                    "type", "PaymentRefunded",
                    "orderId", orderId,
                    "paymentId", payment.getId().toString()
            );
            kafkaTemplate.send(PAYMENT_TOPIC, orderId, refundEvent);
        }
    }
}

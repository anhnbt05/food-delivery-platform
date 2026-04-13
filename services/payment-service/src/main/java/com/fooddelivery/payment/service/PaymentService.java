package com.fooddelivery.payment.service;

import com.fooddelivery.payment.enums.PaymentMethod;
import com.fooddelivery.payment.enums.PaymentStatus;
import com.fooddelivery.payment.model.Payment;
import com.fooddelivery.payment.model.Refund;
import com.fooddelivery.payment.repository.PaymentRepository;
import com.fooddelivery.payment.repository.RefundRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class PaymentService {

    private final PaymentRepository paymentRepository;
    private final RefundRepository refundRepository;

    @Transactional
    public Payment processPayment(UUID orderId, UUID customerId, BigDecimal amount) {
        Payment payment = Payment.builder()
                .orderId(orderId)
                .customerId(customerId)
                .amount(amount)
                .method(PaymentMethod.CREDIT_CARD)  // Default for now
                .status(PaymentStatus.PROCESSING)
                .build();

        payment = paymentRepository.save(payment);

        // Simulate payment processing
        // In production, this would call Stripe/VNPay API
        try {
            // Simulate external API call
            payment.setStatus(PaymentStatus.SUCCESS);
            payment.setProviderTransactionId("txn_" + UUID.randomUUID().toString().substring(0, 8));
            log.info("Payment processed successfully for order: {}", orderId);
        } catch (Exception e) {
            payment.setStatus(PaymentStatus.FAILED);
            payment.setFailureReason(e.getMessage());
            log.error("Payment failed for order: {}", orderId, e);
        }

        return paymentRepository.save(payment);
    }

    public Payment getPaymentByOrderId(UUID orderId) {
        return paymentRepository.findByOrderId(orderId)
                .orElseThrow(() -> new RuntimeException("Payment not found for order: " + orderId));
    }

    @Transactional
    public Refund initiateRefund(UUID paymentId, String reason) {
        Payment payment = paymentRepository.findById(paymentId)
                .orElseThrow(() -> new RuntimeException("Payment not found"));

        payment.setStatus(PaymentStatus.REFUNDED);
        paymentRepository.save(payment);

        Refund refund = Refund.builder()
                .payment(payment)
                .amount(payment.getAmount())
                .reason(reason)
                .status("COMPLETED")
                .build();

        log.info("Refund initiated for payment: {}", paymentId);
        return refundRepository.save(refund);
    }
}

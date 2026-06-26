package com.flashsale.payment.messaging;

import com.flashsale.order.messaging.OrderEvent;
import com.flashsale.payment.dto.PaymentRequest;
import com.flashsale.payment.service.PaymentService;
import com.flashsale.shared.config.KafkaConfig;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class PaymentRequestedConsumer {

    private final PaymentService paymentService;

    @KafkaListener(topics = KafkaConfig.PAYMENT_REQUESTED_TOPIC, groupId = "payment-group")
    public void consumePaymentRequest(OrderEvent event) {
        log.info("Received payment request event from Kafka for order ID: {}, amount: {}", 
                event.getOrderId(), event.getTotalPrice());

        PaymentRequest paymentRequest = PaymentRequest.builder()
                .orderId(event.getOrderId())
                .userId(event.getUserId())
                .amount(event.getTotalPrice())
                .build();

        try {
            paymentService.processPayment(paymentRequest);
            log.info("Successfully processed payment request for order ID: {}", event.getOrderId());
        } catch (Exception e) {
            log.warn("Failed to process simulated payment request for order ID: {}. Error: {}", 
                    event.getOrderId(), e.getMessage());
        }
    }
}

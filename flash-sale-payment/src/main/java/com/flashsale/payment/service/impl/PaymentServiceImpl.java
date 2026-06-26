package com.flashsale.payment.service.impl;

import com.flashsale.payment.dto.PaymentRequest;
import com.flashsale.payment.dto.PaymentResponse;
import com.flashsale.payment.entity.Payment;
import com.flashsale.payment.entity.PaymentStatus;
import com.flashsale.payment.messaging.PaymentEvent;
import com.flashsale.payment.repository.PaymentRepository;
import com.flashsale.payment.service.PaymentService;
import com.flashsale.shared.config.KafkaConfig;
import com.flashsale.shared.exception.BadRequestException;
import com.flashsale.shared.exception.ResourceNotFoundException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Random;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class PaymentServiceImpl implements PaymentService {

    private final PaymentRepository paymentRepository;
    private final KafkaTemplate<String, Object> kafkaTemplate;
    private final Random random = new Random();

    @Override
    @Transactional
    public PaymentResponse processPayment(PaymentRequest request) {
        log.info("Processing payment for order ID: {}, amount: {}", request.getOrderId(), request.getAmount());

        // Check if payment already exists for this order
        if (paymentRepository.findByOrderId(request.getOrderId()).isPresent()) {
            throw new BadRequestException("Payment already exists for order ID " + request.getOrderId());
        }

        // 80/20 simulation
        boolean isSuccess = random.nextDouble() < 0.8;
        PaymentStatus status = isSuccess ? PaymentStatus.COMPLETED : PaymentStatus.FAILED;

        Payment payment = Payment.builder()
                .orderId(request.getOrderId())
                .userId(request.getUserId())
                .amount(request.getAmount())
                .status(status)
                .transactionId(UUID.randomUUID().toString())
                .build();

        Payment savedPayment = paymentRepository.save(payment);
        log.info("Payment saved with ID: {} and status: {}", savedPayment.getId(), savedPayment.getStatus());

        // Publish success/failed event
        publishPaymentEvent(savedPayment);

        return mapToResponse(savedPayment);
    }

    @Override
    @Transactional
    public PaymentResponse forcePaymentStatus(Long orderId, PaymentStatus status) {
        log.info("Forcing payment status for order ID: {} to {}", orderId, status);

        if (status != PaymentStatus.COMPLETED && status != PaymentStatus.FAILED) {
            throw new BadRequestException("Can only force payment status to COMPLETED or FAILED");
        }

        // If payment doesn't exist, create a new one with forced status, otherwise update existing
        Payment payment = paymentRepository.findByOrderId(orderId)
                .orElseGet(() -> Payment.builder()
                        .orderId(orderId)
                        .userId(1L) // fallback user ID if not exist
                        .amount(java.math.BigDecimal.ZERO) // fallback amount
                        .build());

        payment.setStatus(status);
        payment.setTransactionId(UUID.randomUUID().toString());
        payment.setUpdatedAt(LocalDateTime.now());
        Payment updatedPayment = paymentRepository.save(payment);

        log.info("Payment status forced to {} for order ID: {}", status, orderId);

        // Publish success/failed event
        publishPaymentEvent(updatedPayment);

        return mapToResponse(updatedPayment);
    }

    @Override
    @Transactional(readOnly = true)
    public PaymentResponse getPaymentByOrderId(Long orderId) {
        Payment payment = paymentRepository.findByOrderId(orderId)
                .orElseThrow(() -> new ResourceNotFoundException("Payment not found for order ID " + orderId));
        return mapToResponse(payment);
    }

    private void publishPaymentEvent(Payment payment) {
        String topic = payment.getStatus() == PaymentStatus.COMPLETED 
                ? KafkaConfig.PAYMENT_SUCCESS_TOPIC 
                : KafkaConfig.PAYMENT_FAILED_TOPIC;

        PaymentEvent event = PaymentEvent.builder()
                .paymentId(payment.getId())
                .orderId(payment.getOrderId())
                .userId(payment.getUserId())
                .amount(payment.getAmount())
                .status(payment.getStatus().name())
                .transactionId(payment.getTransactionId())
                .eventType(payment.getStatus() == PaymentStatus.COMPLETED ? "PAYMENT_SUCCESSFUL" : "PAYMENT_FAILED")
                .build();

        try {
            kafkaTemplate.send(topic, String.valueOf(payment.getOrderId()), event);
            log.info("Published payment event to topic '{}' for order ID: {}", topic, payment.getOrderId());
        } catch (Exception e) {
            log.error("Failed to publish payment event to Kafka for order ID: {}. Error: {}", 
                    payment.getOrderId(), e.getMessage(), e);
        }
    }

    private PaymentResponse mapToResponse(Payment payment) {
        return PaymentResponse.builder()
                .id(payment.getId())
                .orderId(payment.getOrderId())
                .userId(payment.getUserId())
                .amount(payment.getAmount())
                .status(payment.getStatus())
                .transactionId(payment.getTransactionId())
                .createdAt(payment.getCreatedAt())
                .updatedAt(payment.getUpdatedAt())
                .build();
    }
}

package com.flashsale.order.service.impl;

import com.flashsale.inventory.entity.FlashSaleProduct;
import com.flashsale.inventory.repository.FlashSaleProductRepository;
import com.flashsale.inventory.service.InventoryService;
import com.flashsale.order.dto.OrderRequest;
import com.flashsale.order.dto.OrderResponse;
import com.flashsale.order.entity.Order;
import com.flashsale.order.entity.OrderStatus;
import com.flashsale.order.messaging.OrderEvent;
import com.flashsale.order.repository.OrderRepository;
import com.flashsale.order.service.OrderService;
import com.flashsale.shared.config.KafkaConfig;
import com.flashsale.shared.exception.BadRequestException;
import com.flashsale.shared.exception.ResourceNotFoundException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class OrderServiceImpl implements OrderService {

    private final OrderRepository orderRepository;
    private final FlashSaleProductRepository flashSaleProductRepository;
    private final InventoryService inventoryService;
    private final KafkaTemplate<String, Object> kafkaTemplate;

    @Override
    @Transactional
    public OrderResponse placeOrder(OrderRequest request, String idempotencyKey) {
        log.info("Placing order for product: {}, user: {}, idempotencyKey: {}", 
                request.getProductId(), request.getUserId(), idempotencyKey);

        // 1. Idempotency-Key support: Check if this idempotency key was already processed
        if (idempotencyKey != null && !idempotencyKey.trim().isEmpty()) {
            Optional<Order> existingOrder = orderRepository.findByIdempotencyKey(idempotencyKey);
            if (existingOrder.isPresent()) {
                log.info("Duplicate request detected for idempotency key: {}. Returning existing order ID: {}", 
                        idempotencyKey, existingOrder.get().getId());
                return mapToResponse(existingOrder.get());
            }
        }

        // 2. Fetch flash sale product details
        FlashSaleProduct product = flashSaleProductRepository.findById(request.getProductId())
                .orElseThrow(() -> new ResourceNotFoundException("Flash sale product not found with ID " + request.getProductId()));

        // 3. Sale window validation
        LocalDateTime now = LocalDateTime.now();
        if (now.isBefore(product.getStartTime())) {
            throw new BadRequestException("Flash sale has not started yet. Starts at: " + product.getStartTime());
        }
        if (now.isAfter(product.getEndTime())) {
            throw new BadRequestException("Flash sale has already ended. Ended at: " + product.getEndTime());
        }

        // 4. One order per user validation (per product)
        boolean alreadyOrdered = orderRepository.existsByUserIdAndProductIdAndStatusIn(
                request.getUserId(), request.getProductId(), List.of(OrderStatus.PENDING, OrderStatus.PAID));
        if (alreadyOrdered) {
            throw new BadRequestException("User has already placed an active order for this flash sale product");
        }

        // 5. Redis inventory reservation
        inventoryService.reserve(request.getProductId(), request.getQuantity());

        // 6. Save order in PENDING status in DB
        BigDecimal totalPrice = product.getPrice().multiply(BigDecimal.valueOf(request.getQuantity()));
        Order order = Order.builder()
                .productId(request.getProductId())
                .userId(request.getUserId())
                .quantity(request.getQuantity())
                .totalPrice(totalPrice)
                .status(OrderStatus.PENDING)
                .idempotencyKey(idempotencyKey)
                .build();

        Order savedOrder = orderRepository.save(order);
        log.info("Saved order in PENDING state with ID: {}", savedOrder.getId());

        // 7. Publish Event to Kafka (payment.requested topic)
        OrderEvent event = OrderEvent.builder()
                .orderId(savedOrder.getId())
                .productId(savedOrder.getProductId())
                .userId(savedOrder.getUserId())
                .quantity(savedOrder.getQuantity())
                .totalPrice(savedOrder.getTotalPrice())
                .status(savedOrder.getStatus().name())
                .eventType("ORDER_CREATED")
                .build();

        try {
            kafkaTemplate.send(KafkaConfig.PAYMENT_REQUESTED_TOPIC, String.valueOf(savedOrder.getId()), event);
            log.info("Published payment request event to Kafka topic '{}' for order ID: {}", 
                    KafkaConfig.PAYMENT_REQUESTED_TOPIC, savedOrder.getId());
        } catch (Exception e) {
            log.error("Failed to publish payment request event to Kafka for order ID: {}. Error: {}", 
                    savedOrder.getId(), e.getMessage(), e);
            // In a production app, we would handle transactional outbox pattern or fail order creation.
            // For now, we log the failure but let the order reservation succeed as requested.
        }

        return mapToResponse(savedOrder);
    }

    @Override
    @Transactional(readOnly = true)
    public OrderResponse getOrderById(Long id) {
        Order order = orderRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Order not found with ID " + id));
        return mapToResponse(order);
    }

    @Override
    @Transactional(readOnly = true)
    public List<OrderResponse> getOrdersByUserId(Long userId) {
        return orderRepository.findByUserId(userId).stream()
                .map(this::mapToResponse)
                .collect(Collectors.toList());
    }

    private OrderResponse mapToResponse(Order order) {
        return OrderResponse.builder()
                .id(order.getId())
                .productId(order.getProductId())
                .userId(order.getUserId())
                .quantity(order.getQuantity())
                .totalPrice(order.getTotalPrice())
                .status(order.getStatus())
                .createdAt(order.getCreatedAt())
                .updatedAt(order.getUpdatedAt())
                .build();
    }
}

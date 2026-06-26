package com.flashsale.order.messaging;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class OrderEvent {
    private Long orderId;
    private Long productId;
    private Long userId;
    private Integer quantity;
    private BigDecimal totalPrice;
    private String status;
    private String eventType; // e.g. "ORDER_CREATED", "ORDER_CANCELLED", "ORDER_PAID"
}

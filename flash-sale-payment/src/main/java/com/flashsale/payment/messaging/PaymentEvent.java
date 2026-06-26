package com.flashsale.payment.messaging;

import lombok.*;
import java.math.BigDecimal;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PaymentEvent {
    private Long paymentId;
    private Long orderId;
    private Long userId;
    private BigDecimal amount;
    private String status; // COMPLETED, FAILED
    private String transactionId;
    private String eventType; // PAYMENT_SUCCESSFUL, PAYMENT_FAILED
}

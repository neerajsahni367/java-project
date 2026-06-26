package com.flashsale.payment.service;

import com.flashsale.payment.dto.PaymentRequest;
import com.flashsale.payment.dto.PaymentResponse;
import com.flashsale.payment.entity.PaymentStatus;

public interface PaymentService {
    PaymentResponse processPayment(PaymentRequest request);
    PaymentResponse forcePaymentStatus(Long orderId, PaymentStatus status);
    PaymentResponse getPaymentByOrderId(Long orderId);
}

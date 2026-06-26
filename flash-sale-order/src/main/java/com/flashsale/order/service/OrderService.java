package com.flashsale.order.service;

import com.flashsale.order.dto.OrderRequest;
import com.flashsale.order.dto.OrderResponse;

import java.util.List;

public interface OrderService {
    OrderResponse placeOrder(OrderRequest request, String idempotencyKey);
    OrderResponse getOrderById(Long id);
    List<OrderResponse> getOrdersByUserId(Long userId);
}

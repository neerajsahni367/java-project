package com.flashsale.order;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.flashsale.order.controller.OrderController;
import com.flashsale.order.dto.OrderRequest;
import com.flashsale.order.dto.OrderResponse;
import com.flashsale.order.entity.OrderStatus;
import com.flashsale.order.service.OrderService;
import com.flashsale.shared.exception.ResourceNotFoundException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Collections;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(OrderController.class)
public class OrderControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private OrderService orderService;

    @Autowired
    private ObjectMapper objectMapper;

    private OrderRequest orderRequest;
    private OrderResponse orderResponse;

    @BeforeEach
    void setUp() {
        orderRequest = OrderRequest.builder()
                .productId(1L)
                .userId(100L)
                .quantity(2)
                .build();

        orderResponse = OrderResponse.builder()
                .id(10L)
                .productId(1L)
                .userId(100L)
                .quantity(2)
                .totalPrice(BigDecimal.valueOf(199.98))
                .status(OrderStatus.PENDING)
                .createdAt(LocalDateTime.now())
                .updatedAt(LocalDateTime.now())
                .build();
    }

    @Test
    void testPlaceOrder_Success() throws Exception {
        when(orderService.placeOrder(any(OrderRequest.class), eq("key-123")))
                .thenReturn(orderResponse);

        mockMvc.perform(post("/api/orders")
                        .header("Idempotency-Key", "key-123")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(orderRequest)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(10L))
                .andExpect(jsonPath("$.status").value("PENDING"))
                .andExpect(jsonPath("$.totalPrice").value(199.98));
    }

    @Test
    void testPlaceOrder_InvalidPayload() throws Exception {
        OrderRequest invalidRequest = OrderRequest.builder()
                .productId(null)
                .userId(100L)
                .quantity(-1)
                .build();

        mockMvc.perform(post("/api/orders")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(invalidRequest)))
                .andExpect(status().isBadRequest());
    }

    @Test
    void testGetOrderById_Success() throws Exception {
        when(orderService.getOrderById(10L)).thenReturn(orderResponse);

        mockMvc.perform(get("/api/orders/10"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(10L));
    }

    @Test
    void testGetOrderById_NotFound() throws Exception {
        when(orderService.getOrderById(99L)).thenThrow(new ResourceNotFoundException("Order not found with ID 99"));

        mockMvc.perform(get("/api/orders/99"))
                .andExpect(status().isNotFound());
    }

    @Test
    void testGetOrdersByUserId_Success() throws Exception {
        when(orderService.getOrdersByUserId(100L)).thenReturn(Collections.singletonList(orderResponse));

        mockMvc.perform(get("/api/orders/user/100"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].userId").value(100L));
    }
}

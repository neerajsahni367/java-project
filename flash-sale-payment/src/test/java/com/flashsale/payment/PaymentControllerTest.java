package com.flashsale.payment;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.flashsale.payment.controller.PaymentController;
import com.flashsale.payment.dto.PaymentRequest;
import com.flashsale.payment.dto.PaymentResponse;
import com.flashsale.payment.entity.PaymentStatus;
import com.flashsale.payment.service.PaymentService;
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
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(PaymentController.class)
public class PaymentControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private PaymentService paymentService;

    @Autowired
    private ObjectMapper objectMapper;

    private PaymentRequest paymentRequest;
    private PaymentResponse paymentResponse;

    @BeforeEach
    void setUp() {
        paymentRequest = PaymentRequest.builder()
                .orderId(10L)
                .userId(100L)
                .amount(BigDecimal.valueOf(199.98))
                .build();

        paymentResponse = PaymentResponse.builder()
                .id(20L)
                .orderId(10L)
                .userId(100L)
                .amount(BigDecimal.valueOf(199.98))
                .status(PaymentStatus.COMPLETED)
                .transactionId(UUID.randomUUID().toString())
                .createdAt(LocalDateTime.now())
                .updatedAt(LocalDateTime.now())
                .build();
    }

    @Test
    void testProcessPayment_Success() throws Exception {
        when(paymentService.processPayment(any(PaymentRequest.class))).thenReturn(paymentResponse);

        mockMvc.perform(post("/api/payments")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(paymentRequest)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(20L))
                .andExpect(jsonPath("$.status").value("COMPLETED"));
    }

    @Test
    void testGetPaymentByOrderId_Success() throws Exception {
        when(paymentService.getPaymentByOrderId(10L)).thenReturn(paymentResponse);

        mockMvc.perform(get("/api/payments/order/10"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.orderId").value(10L));
    }

    @Test
    void testGetPaymentByOrderId_NotFound() throws Exception {
        when(paymentService.getPaymentByOrderId(99L)).thenThrow(new ResourceNotFoundException("Payment not found for order ID 99"));

        mockMvc.perform(get("/api/payments/order/99"))
                .andExpect(status().isNotFound());
    }

    @Test
    void testForcePayment_Success() throws Exception {
        paymentResponse.setStatus(PaymentStatus.FAILED);
        when(paymentService.forcePaymentStatus(eq(10L), eq(PaymentStatus.FAILED))).thenReturn(paymentResponse);

        mockMvc.perform(post("/api/payments/order/10/force")
                        .param("status", "FAILED"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("FAILED"));
    }
}

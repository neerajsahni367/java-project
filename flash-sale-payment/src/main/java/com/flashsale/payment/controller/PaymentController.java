package com.flashsale.payment.controller;

import com.flashsale.payment.dto.PaymentRequest;
import com.flashsale.payment.dto.PaymentResponse;
import com.flashsale.payment.entity.PaymentStatus;
import com.flashsale.payment.service.PaymentService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/payments")
@RequiredArgsConstructor
@Tag(name = "Payment Transaction Management", description = "Endpoints for simulating and recording customer order payments")
public class PaymentController {

    private final PaymentService paymentService;

    @PostMapping
    @Operation(summary = "Process payment for an order", description = "Simulates merchant gateway checkout, updates order transaction (80% success rate)")
    public ResponseEntity<PaymentResponse> processPayment(@Valid @RequestBody PaymentRequest request) {
        PaymentResponse response = paymentService.processPayment(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @GetMapping("/order/{orderId}")
    @Operation(summary = "Get payment transaction by Order ID", description = "Queries payment history for a specific order")
    public ResponseEntity<PaymentResponse> getPaymentByOrderId(@PathVariable Long orderId) {
        PaymentResponse response = paymentService.getPaymentByOrderId(orderId);
        return ResponseEntity.ok(response);
    }

    @PostMapping("/order/{orderId}/force")
    @Operation(summary = "Force a payment outcome", description = "Bypasses simulation and forces status to COMPLETED or FAILED for admin testing")
    public ResponseEntity<PaymentResponse> forcePayment(
            @PathVariable Long orderId,
            @Parameter(description = "Forced outcome status: COMPLETED or FAILED", required = true)
            @RequestParam PaymentStatus status) {
        PaymentResponse response = paymentService.forcePaymentStatus(orderId, status);
        return ResponseEntity.ok(response);
    }
}

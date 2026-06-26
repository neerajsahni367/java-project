package com.flashsale.inventory.controller;

import com.flashsale.inventory.dto.FlashSaleProductRequest;
import com.flashsale.inventory.dto.FlashSaleProductResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Collections;
import java.util.List;

@RestController
@RequestMapping("/api/products")
@Tag(name = "Product Inventory Management", description = "Endpoints for managing and checking flash sale products and stocks")
public class FlashSaleProductController {

    @PostMapping
    @Operation(summary = "Create a new flash sale product", description = "Registers a product with standard stock and time bounds")
    public ResponseEntity<FlashSaleProductResponse> createProduct(@Valid @RequestBody FlashSaleProductRequest request) {
        // Stub implementation
        FlashSaleProductResponse mockResponse = FlashSaleProductResponse.builder()
                .id(1L)
                .name(request.getName())
                .description(request.getDescription())
                .price(request.getPrice())
                .originalPrice(request.getOriginalPrice())
                .stock(request.getStock())
                .startTime(request.getStartTime())
                .endTime(request.getEndTime())
                .createdAt(LocalDateTime.now())
                .updatedAt(LocalDateTime.now())
                .build();
        return ResponseEntity.status(HttpStatus.CREATED).body(mockResponse);
    }

    @GetMapping
    @Operation(summary = "List all flash sale products", description = "Fetches all flash sale products configured in the system")
    public ResponseEntity<List<FlashSaleProductResponse>> getAllProducts() {
        // Stub implementation
        FlashSaleProductResponse mockResponse = FlashSaleProductResponse.builder()
                .id(1L)
                .name("Sample Flash Product")
                .description("High-demand product on sale")
                .price(BigDecimal.valueOf(99.99))
                .originalPrice(BigDecimal.valueOf(299.99))
                .stock(100)
                .startTime(LocalDateTime.now().plusHours(1))
                .endTime(LocalDateTime.now().plusHours(2))
                .createdAt(LocalDateTime.now())
                .updatedAt(LocalDateTime.now())
                .build();
        return ResponseEntity.ok(Collections.singletonList(mockResponse));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get product details by ID", description = "Retrieves stock levels and timing for a specific product")
    public ResponseEntity<FlashSaleProductResponse> getProductById(@PathVariable Long id) {
        // Stub implementation
        FlashSaleProductResponse mockResponse = FlashSaleProductResponse.builder()
                .id(id)
                .name("Sample Flash Product")
                .description("High-demand product on sale")
                .price(BigDecimal.valueOf(99.99))
                .originalPrice(BigDecimal.valueOf(299.99))
                .stock(100)
                .startTime(LocalDateTime.now().plusHours(1))
                .endTime(LocalDateTime.now().plusHours(2))
                .createdAt(LocalDateTime.now())
                .updatedAt(LocalDateTime.now())
                .build();
        return ResponseEntity.ok(mockResponse);
    }
}

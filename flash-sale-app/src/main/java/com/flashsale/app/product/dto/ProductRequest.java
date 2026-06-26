package com.flashsale.app.product.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.*;

import java.math.BigDecimal;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "Request payload for creating/updating a Product")
public class ProductRequest {

    @NotBlank(message = "Product SKU is required")
    @Schema(description = "Unique SKU of the product", example = "PROD-12345")
    private String sku;

    @NotBlank(message = "Product name is required")
    @Schema(description = "Name of the product", example = "iPhone 15 Pro")
    private String name;

    @Schema(description = "Description of the product", example = "Latest Apple smartphone with titanium design")
    private String description;

    @NotNull(message = "Product price is required")
    @DecimalMin(value = "0.0", inclusive = false, message = "Product price must be greater than zero")
    @Schema(description = "Price of the product", example = "999.99")
    private BigDecimal price;

    @NotNull(message = "Product stock is required")
    @Min(value = 0, message = "Product stock cannot be negative")
    @Schema(description = "Available stock of the product", example = "100")
    private Integer stock;
}

package com.flashsale.app.product.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "Response object representing a Product")
public class ProductResponse {

    @Schema(description = "ID of the product", example = "1")
    private Long id;

    @Schema(description = "Unique SKU of the product", example = "PROD-12345")
    private String sku;

    @Schema(description = "Name of the product", example = "iPhone 15 Pro")
    private String name;

    @Schema(description = "Description of the product", example = "Latest Apple smartphone with titanium design")
    private String description;

    @Schema(description = "Price of the product", example = "999.99")
    private BigDecimal price;

    @Schema(description = "Available stock of the product", example = "100")
    private Integer stock;

    @Schema(description = "Timestamp when product was created")
    private LocalDateTime createdAt;

    @Schema(description = "Timestamp when product was last updated")
    private LocalDateTime updatedAt;
}

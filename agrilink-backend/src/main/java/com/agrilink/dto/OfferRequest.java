package com.agrilink.dto;

import jakarta.validation.constraints.*;
import lombok.Data;

import java.math.BigDecimal;

@Data
public class OfferRequest {

    @NotBlank(message = "Product ID is required")
    private String productId;

    @NotNull(message = "Offered price is required")
    @DecimalMin(value = "0.01", message = "Price must be greater than 0")
    private BigDecimal offeredPrice;

    @NotNull(message = "Quantity is required")
    @Min(value = 1, message = "Quantity must be at least 1")
    private Integer quantity;

    private String message;
}

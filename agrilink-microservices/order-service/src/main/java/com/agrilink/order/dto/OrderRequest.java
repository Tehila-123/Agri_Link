package com.agrilink.order.dto;

import jakarta.validation.constraints.*;
import lombok.Data;

@Data
public class OrderRequest {
    @NotBlank private String productId;
    @NotNull @Min(1) private Integer quantity;
    @NotBlank private String deliveryAddress;
    private String notes;
}

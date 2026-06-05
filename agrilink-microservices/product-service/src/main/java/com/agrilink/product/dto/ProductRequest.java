package com.agrilink.product.dto;

import jakarta.validation.constraints.*;
import lombok.Data;
import java.math.BigDecimal;

@Data
public class ProductRequest {
    @NotBlank private String name;
    private String description;
    @NotBlank private String category;
    @NotNull @DecimalMin("0.01") private BigDecimal price;
    @NotNull @Min(1) private Integer quantity;
    private String unit;
    @NotBlank private String location;
    private String imageUrl;
}

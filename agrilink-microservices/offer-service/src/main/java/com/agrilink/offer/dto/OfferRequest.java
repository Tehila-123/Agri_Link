package com.agrilink.offer.dto;

import jakarta.validation.constraints.*;
import lombok.Data;
import java.math.BigDecimal;

@Data
public class OfferRequest {
    @NotBlank  private String productId;
    @NotNull @DecimalMin("0.01") private BigDecimal offeredPrice;
    @NotNull @Min(1) private Integer quantity;
    private String message;
}

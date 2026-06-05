package com.agrilink.order.dto;

import lombok.Data;
import java.math.BigDecimal;

/** Mirror of product-service's Product model — only the fields we need */
@Data
public class ProductResponse {
    private String id;
    private String farmerId;
    private String farmerName;
    private String name;
    private BigDecimal price;
    private Integer quantity;
    private String unit;
    private boolean active;
}

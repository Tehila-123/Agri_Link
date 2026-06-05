package com.agrilink.offer.dto;

import lombok.Data;
import java.math.BigDecimal;

@Data
public class ProductResponse {
    private String id;
    private String farmerId;
    private String farmerName;
    private String name;
    private BigDecimal price;
}

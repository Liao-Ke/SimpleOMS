package com.example.order.dto;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
public class OrderItemVO {

    private Long id;
    private Long productId;
    private String productName;
    private String productNoSnapshot;
    private String productNameSnapshot;
    private String productSpecSnapshot;
    private String productUnitSnapshot;
    private BigDecimal unitPrice;
    private BigDecimal costPriceSnapshot;
    private BigDecimal profitAmount;
    private Integer quantity;
    private BigDecimal discount;
    private BigDecimal originalAmount;
    private BigDecimal productDiscountAmount;
    private BigDecimal orderDiscountAmount;
    private BigDecimal lineAmount;
    private Integer shippedQuantity;
    private Integer returnedQuantity;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
}

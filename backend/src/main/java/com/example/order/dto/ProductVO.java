package com.example.order.dto;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
public class ProductVO {

    private Long id;
    private String productNo;
    private String name;
    private String category;
    private String spec;
    private String unit;
    private BigDecimal price;
    private BigDecimal costPrice;
    private String description;
    private Integer stock;
    private Integer warningStock;
    private Boolean discountAllowed;
    private BigDecimal defaultDiscount;
    private String status;
    private String statusText;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
}

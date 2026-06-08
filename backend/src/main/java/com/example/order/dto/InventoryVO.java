package com.example.order.dto;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class InventoryVO {

    private Long id;
    private Long productId;
    private String productNo;
    private String productName;
    private String category;
    private String spec;
    private String unit;
    private Integer warningStock;
    private String productStatus;
    private String productStatusText;
    private Integer actualStock;
    private Integer occupiedStock;
    private Integer availableStock;
    private Boolean warning;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
}

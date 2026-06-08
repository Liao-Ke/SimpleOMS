package com.example.order.dto;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class InventoryFlowVO {

    private Long id;
    private String flowNo;
    private String flowType;
    private String flowTypeText;
    private Long productId;
    private String productNoSnapshot;
    private String productNameSnapshot;
    private Long orderId;
    private String orderNoSnapshot;
    private Long customerId;
    private String customerNameSnapshot;
    private Long operatorUserId;
    private String operatorUsernameSnapshot;
    private Integer beforeActualStock;
    private Integer changeActualStock;
    private Integer afterActualStock;
    private Integer beforeOccupiedStock;
    private Integer changeOccupiedStock;
    private Integer afterOccupiedStock;
    private Integer beforeAvailableStock;
    private Integer changeAvailableStock;
    private Integer afterAvailableStock;
    private String remark;
    private LocalDateTime createTime;
}

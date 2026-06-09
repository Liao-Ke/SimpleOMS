package com.example.order.dto;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
public class ReceivableVO {

    private Long orderId;
    private String orderNo;
    private Long userId;
    private String username;
    private Long customerId;
    private String customerNameSnapshot;
    private Integer orderStatus;
    private String orderStatusText;
    private BigDecimal receivableAmount;
    private BigDecimal receivedAmount;
    private BigDecimal refundedAmount;
    private BigDecimal netReceivedAmount;
    private BigDecimal unpaidAmount;
    private String paymentStatus;
    private String paymentStatusText;
    private LocalDateTime orderCreateTime;
    private LocalDateTime orderUpdateTime;
}

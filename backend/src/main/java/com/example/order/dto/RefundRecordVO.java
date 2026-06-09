package com.example.order.dto;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
public class RefundRecordVO {

    private Long id;
    private Long orderId;
    private String orderNoSnapshot;
    private Long customerId;
    private String customerNameSnapshot;
    private BigDecimal amount;
    private String refundMethod;
    private String refundNo;
    private String reason;
    private Long operatorUserId;
    private String operatorUsernameSnapshot;
    private String remark;
    private LocalDateTime createTime;
}

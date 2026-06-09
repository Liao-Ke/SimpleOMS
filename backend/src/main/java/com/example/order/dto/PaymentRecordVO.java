package com.example.order.dto;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
public class PaymentRecordVO {

    private Long id;
    private Long orderId;
    private String orderNoSnapshot;
    private Long customerId;
    private String customerNameSnapshot;
    private BigDecimal amount;
    private String paymentMethod;
    private String paymentNo;
    private Long operatorUserId;
    private String operatorUsernameSnapshot;
    private String remark;
    private LocalDateTime createTime;
}

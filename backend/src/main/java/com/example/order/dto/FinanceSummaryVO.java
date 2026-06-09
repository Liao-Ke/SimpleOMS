package com.example.order.dto;

import lombok.Data;

import java.math.BigDecimal;

@Data
public class FinanceSummaryVO {

    private BigDecimal receivedAmount;
    private BigDecimal refundedAmount;
    private BigDecimal netReceivedAmount;
    private BigDecimal unpaidAmount;
    private String paymentStatus;
    private String paymentStatusText;
}

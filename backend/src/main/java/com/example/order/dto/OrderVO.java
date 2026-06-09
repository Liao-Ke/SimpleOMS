package com.example.order.dto;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Data
public class OrderVO {

    private Long id;
    private String orderNo;
    private Long userId;
    private String username;
    private Long productId;
    private String productName;
    private String productNoSnapshot;
    private String productNameSnapshot;
    private String productSpecSnapshot;
    private String productUnitSnapshot;
    private BigDecimal costPriceSnapshot;
    private BigDecimal profitAmount;
    private List<OrderItemVO> items;
    private Integer itemCount;
    private Long customerId;
    private String customerName;
    private Long customerAddressId;
    private Long ownerUserId;
    private String ownerUsername;
    private String customerNameSnapshot;
    private String customerContactNameSnapshot;
    private String customerContactPhoneSnapshot;
    private String addressSnapshot;
    private BigDecimal unitPrice;
    private Integer quantity;
    private BigDecimal totalAmount;
    private BigDecimal originalAmount;
    private BigDecimal productDiscountAmount;
    private BigDecimal orderDiscountAmount;
    private BigDecimal concessionAmount;
    private BigDecimal concessionRate;
    private BigDecimal receivedAmount;
    private BigDecimal refundedAmount;
    private BigDecimal netReceivedAmount;
    private BigDecimal unpaidAmount;
    private String paymentStatus;
    private String paymentStatusText;
    private Integer approvalStatus;
    private String approvalStatusText;
    private String approvalReason;
    private Long approvalOperatorUserId;
    private String approvalOperatorUsername;
    private String approvalRemark;
    private LocalDateTime approvalTime;
    private String address;
    private Integer status;
    private String statusText;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
}

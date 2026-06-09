package com.example.order.dto;

import jakarta.validation.Valid;
import lombok.Data;

import java.math.BigDecimal;
import java.util.List;

@Data
public class OrderCreateRequest {

    private Long productId;

    private Long customerId;

    private Long customerAddressId;

    private Integer quantity;

    private String address;

    private BigDecimal orderDiscountAmount;

    @Valid
    private List<OrderItemRequest> items;
}

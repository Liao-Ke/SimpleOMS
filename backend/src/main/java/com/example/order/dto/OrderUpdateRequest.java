package com.example.order.dto;

import jakarta.validation.Valid;
import lombok.Data;

import java.math.BigDecimal;
import java.util.List;

@Data
public class OrderUpdateRequest {

    private Integer quantity;

    private Long customerId;

    private Long customerAddressId;

    private String address;

    private BigDecimal orderDiscountAmount;

    @Valid
    private List<OrderItemRequest> items;
}

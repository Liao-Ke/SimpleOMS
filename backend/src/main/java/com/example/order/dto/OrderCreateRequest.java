package com.example.order.dto;

import jakarta.validation.Valid;
import lombok.Data;

import java.util.List;

@Data
public class OrderCreateRequest {

    private Long productId;

    private Long customerId;

    private Long customerAddressId;

    private Integer quantity;

    private String address;

    @Valid
    private List<OrderItemRequest> items;
}

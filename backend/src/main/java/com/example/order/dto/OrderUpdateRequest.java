package com.example.order.dto;

import jakarta.validation.Valid;
import lombok.Data;

import java.util.List;

@Data
public class OrderUpdateRequest {

    private Integer quantity;

    private Long customerId;

    private Long customerAddressId;

    private String address;

    @Valid
    private List<OrderItemRequest> items;
}

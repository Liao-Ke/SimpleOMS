package com.example.order.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class OrderUpdateRequest {

    @NotNull(message = "订购数量必须大于0")
    @Min(value = 1, message = "订购数量必须大于0")
    private Integer quantity;

    private Long customerId;

    private Long customerAddressId;

    private String address;
}

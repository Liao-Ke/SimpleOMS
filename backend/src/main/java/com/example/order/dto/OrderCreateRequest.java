package com.example.order.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class OrderCreateRequest {

    @NotNull(message = "产品不能为空")
    private Long productId;

    private Long customerId;

    private Long customerAddressId;

    @NotNull(message = "订购数量必须大于0")
    @Min(value = 1, message = "订购数量必须大于0")
    private Integer quantity;

    private String address;
}

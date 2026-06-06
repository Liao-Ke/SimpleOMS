package com.example.order.dto;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class OrderStatusRequest {

    @NotNull(message = "状态值不能为空")
    private Integer status;
}

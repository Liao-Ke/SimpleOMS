package com.example.order.dto;

import com.example.order.common.ProductStatusEnum;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class ProductStatusRequest {

    @NotNull(message = "商品状态不能为空")
    private ProductStatusEnum status;
}

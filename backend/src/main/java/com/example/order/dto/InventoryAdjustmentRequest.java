package com.example.order.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class InventoryAdjustmentRequest {

    @NotNull(message = "商品不能为空")
    private Long productId;

    @NotNull(message = "调整后实际库存不能为空")
    @Min(value = 0, message = "调整后实际库存不能小于 0")
    private Integer actualStock;

    @Size(max = 500, message = "备注最多 500 个字符")
    private String remark;
}

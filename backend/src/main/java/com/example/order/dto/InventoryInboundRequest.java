package com.example.order.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class InventoryInboundRequest {

    @NotNull(message = "商品不能为空")
    private Long productId;

    @NotNull(message = "入库数量不能为空")
    @Positive(message = "入库数量必须大于 0")
    private Integer quantity;

    @Size(max = 500, message = "备注最多 500 个字符")
    private String remark;
}

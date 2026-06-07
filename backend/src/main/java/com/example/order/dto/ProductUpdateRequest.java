package com.example.order.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.math.BigDecimal;

@Data
public class ProductUpdateRequest {

    @Size(max = 100, message = "产品名称最多 100 个字符")
    private String name;

    @DecimalMin(value = "0.00", message = "产品价格不能小于 0")
    private BigDecimal price;

    @Size(max = 500, message = "产品描述最多 500 个字符")
    private String description;

    @Min(value = 0, message = "产品库存不能小于 0")
    private Integer stock;
}

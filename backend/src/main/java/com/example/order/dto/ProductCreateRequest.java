package com.example.order.dto;

import com.example.order.common.ProductStatusEnum;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.math.BigDecimal;

@Data
public class ProductCreateRequest {

    @Size(max = 32, message = "商品编号最多 32 个字符")
    private String productNo;

    @NotBlank(message = "产品名称不能为空")
    @Size(max = 100, message = "产品名称最多 100 个字符")
    private String name;

    @Size(max = 50, message = "商品分类最多 50 个字符")
    private String category;

    @Size(max = 100, message = "规格型号最多 100 个字符")
    private String spec;

    @Size(max = 20, message = "单位最多 20 个字符")
    private String unit;

    @NotNull(message = "产品价格不能为空")
    @DecimalMin(value = "0.00", message = "产品价格不能小于 0")
    private BigDecimal price;

    @DecimalMin(value = "0.00", message = "成本价不能小于 0")
    private BigDecimal costPrice;

    @Size(max = 500, message = "产品描述最多 500 个字符")
    private String description;

    @NotNull(message = "产品库存不能为空")
    @Min(value = 0, message = "产品库存不能小于 0")
    private Integer stock;

    @Min(value = 0, message = "库存预警值不能小于 0")
    private Integer warningStock;

    private Boolean discountAllowed;

    @DecimalMin(value = "0.00", message = "默认折扣不能小于 0")
    @DecimalMax(value = "1.00", message = "默认折扣不能大于 1")
    private BigDecimal defaultDiscount;

    private ProductStatusEnum status;
}

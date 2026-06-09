package com.example.order.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.math.BigDecimal;

@Data
public class RefundCreateRequest {

    @NotNull(message = "退款金额不能为空")
    @DecimalMin(value = "0.01", message = "退款金额必须大于 0")
    private BigDecimal amount;

    @NotBlank(message = "退款方式不能为空")
    @Size(max = 30, message = "退款方式最多 30 个字符")
    private String refundMethod;

    @Size(max = 64, message = "退款流水号最多 64 个字符")
    private String refundNo;

    @Size(max = 255, message = "退款原因最多 255 个字符")
    private String reason;

    @Size(max = 500, message = "备注最多 500 个字符")
    private String remark;
}

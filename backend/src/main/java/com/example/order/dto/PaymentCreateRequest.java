package com.example.order.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.math.BigDecimal;

@Data
public class PaymentCreateRequest {

    @NotNull(message = "收款金额不能为空")
    @DecimalMin(value = "0.01", message = "收款金额必须大于 0")
    private BigDecimal amount;

    @NotBlank(message = "收款方式不能为空")
    @Size(max = 30, message = "收款方式最多 30 个字符")
    private String paymentMethod;

    @Size(max = 64, message = "收款流水号最多 64 个字符")
    private String paymentNo;

    @Size(max = 500, message = "备注最多 500 个字符")
    private String remark;
}

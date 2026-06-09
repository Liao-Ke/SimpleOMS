package com.example.order.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class OrderApprovalRequest {

    @NotBlank(message = "审批动作不能为空")
    private String action;

    @Size(max = 255, message = "审批备注最多 255 个字符")
    private String remark;
}

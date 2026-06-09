package com.example.order.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class CustomerOwnerRequest {

    @NotNull(message = "负责人不能为空")
    private Long ownerUserId;

    @Size(max = 255, message = "负责人变更备注最多 255 个字符")
    private String remark;
}

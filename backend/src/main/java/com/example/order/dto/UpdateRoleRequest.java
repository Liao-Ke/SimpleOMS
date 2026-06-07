package com.example.order.dto;

import com.example.order.common.UserRoleEnum;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class UpdateRoleRequest {

    @NotNull(message = "角色不能为空")
    private UserRoleEnum role;
}

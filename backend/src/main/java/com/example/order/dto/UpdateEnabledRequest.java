package com.example.order.dto;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class UpdateEnabledRequest {

    @NotNull(message = "enabled 不能为空")
    private Boolean enabled;
}

package com.example.order.dto;

import com.example.order.common.CustomerStatusEnum;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class CustomerCreateRequest {

    @NotBlank(message = "客户名称不能为空")
    @Size(max = 100, message = "客户名称最多 100 个字符")
    private String name;

    @NotBlank(message = "联系人不能为空")
    @Size(max = 50, message = "联系人最多 50 个字符")
    private String contactName;

    @NotBlank(message = "联系电话不能为空")
    @Size(max = 30, message = "联系电话最多 30 个字符")
    private String contactPhone;

    @Size(max = 20, message = "客户等级最多 20 个字符")
    private String level;

    @Size(max = 50, message = "客户来源最多 50 个字符")
    private String source;

    @Size(max = 100, message = "地区最多 100 个字符")
    private String region;

    private Long ownerUserId;

    private CustomerStatusEnum status;

    @Size(max = 500, message = "备注最多 500 个字符")
    private String remark;
}

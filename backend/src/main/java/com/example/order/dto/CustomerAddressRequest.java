package com.example.order.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class CustomerAddressRequest {

    @NotBlank(message = "收货人不能为空")
    @Size(max = 50, message = "收货人最多 50 个字符")
    private String receiverName;

    @NotBlank(message = "收货电话不能为空")
    @Size(max = 30, message = "收货电话最多 30 个字符")
    private String receiverPhone;

    @Size(max = 50, message = "省份最多 50 个字符")
    private String province;

    @Size(max = 50, message = "城市最多 50 个字符")
    private String city;

    @Size(max = 50, message = "区县最多 50 个字符")
    private String district;

    @NotBlank(message = "详细地址不能为空")
    @Size(max = 255, message = "详细地址最多 255 个字符")
    private String detailAddress;

    private Boolean defaultFlag;

    @Size(max = 255, message = "地址备注最多 255 个字符")
    private String remark;
}

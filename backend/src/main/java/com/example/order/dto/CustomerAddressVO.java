package com.example.order.dto;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class CustomerAddressVO {

    private Long id;
    private Long customerId;
    private String receiverName;
    private String receiverPhone;
    private String province;
    private String city;
    private String district;
    private String detailAddress;
    private Boolean defaultFlag;
    private String remark;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
}

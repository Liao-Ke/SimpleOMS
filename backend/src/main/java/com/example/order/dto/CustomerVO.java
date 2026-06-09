package com.example.order.dto;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class CustomerVO {

    private Long id;
    private String customerNo;
    private String name;
    private String contactName;
    private String contactPhone;
    private String level;
    private String source;
    private String region;
    private Long ownerUserId;
    private String ownerUsername;
    private String status;
    private String statusText;
    private String remark;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
}

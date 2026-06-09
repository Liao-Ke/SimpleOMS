package com.example.order.dto;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class CustomerOwnerLogVO {

    private Long id;
    private Long customerId;
    private Long fromOwnerUserId;
    private String fromOwnerUsername;
    private Long toOwnerUserId;
    private String toOwnerUsername;
    private Long operatorUserId;
    private String operatorUsername;
    private String actionType;
    private String remark;
    private LocalDateTime createTime;
}

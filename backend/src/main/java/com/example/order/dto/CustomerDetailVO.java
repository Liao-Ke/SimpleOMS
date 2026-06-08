package com.example.order.dto;

import lombok.Data;
import lombok.EqualsAndHashCode;

import java.util.ArrayList;
import java.util.List;

@Data
@EqualsAndHashCode(callSuper = true)
public class CustomerDetailVO extends CustomerVO {

    private List<CustomerAddressVO> addresses = new ArrayList<>();
    private List<CustomerOwnerLogVO> ownerLogs = new ArrayList<>();
}

package com.example.order.dto;

import lombok.Data;

@Data
public class OrderQueryRequest {

    private int page;
    private int size;
    private String productName;
    private Integer status;
    private String startTime;
    private String endTime;
    private Long userId;
    private String username;

    public int getPage() {
        return page <= 0 ? 1 : page;
    }

    public int getSize() {
        return size <= 0 ? 10 : size;
    }
}

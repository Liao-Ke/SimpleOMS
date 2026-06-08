package com.example.order.common;

public enum ProductStatusEnum {

    ON_SALE("上架"),
    OFF_SALE("下架"),
    DISABLED("停用");

    private final String text;

    ProductStatusEnum(String text) {
        this.text = text;
    }

    public String getText() {
        return text;
    }
}

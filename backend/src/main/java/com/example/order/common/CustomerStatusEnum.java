package com.example.order.common;

public enum CustomerStatusEnum {

    ACTIVE("正常"),
    DISABLED("停用");

    private final String text;

    CustomerStatusEnum(String text) {
        this.text = text;
    }

    public String getText() {
        return text;
    }
}

package com.example.order.common;

public enum PaymentStatusEnum {

    UNPAID("UNPAID", "未收款"),
    PARTIAL("PARTIAL", "部分收款"),
    PAID("PAID", "已收齐"),
    OVERPAID("OVERPAID", "超额收款");

    private final String code;
    private final String text;

    PaymentStatusEnum(String code, String text) {
        this.code = code;
        this.text = text;
    }

    public String getCode() {
        return code;
    }

    public String getText() {
        return text;
    }
}

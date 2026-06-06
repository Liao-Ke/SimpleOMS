package com.example.order.common;

public enum OrderStatusEnum {

    PENDING(0, "待处理"),
    DONE(1, "已完成"),
    CANCELLED(2, "已取消");

    private final int code;
    private final String text;

    OrderStatusEnum(int code, String text) {
        this.code = code;
        this.text = text;
    }

    public int getCode() {
        return code;
    }

    public String getText() {
        return text;
    }

    public static OrderStatusEnum getByCode(int code) {
        for (OrderStatusEnum value : values()) {
            if (value.code == code) {
                return value;
            }
        }
        throw new BusinessException(400, "无效的订单状态: " + code);
    }
}

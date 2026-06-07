package com.example.order.common;

public enum UserRoleEnum {

    ADMIN("管理员"),
    USER("普通用户");

    private final String text;

    UserRoleEnum(String text) {
        this.text = text;
    }

    public String getText() {
        return text;
    }
}

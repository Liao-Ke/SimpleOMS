package com.example.order.common;

public enum InventoryFlowTypeEnum {

    INBOUND("入库"),
    ADJUSTMENT("库存调整"),
    ORDER_OCCUPY("订单占用"),
    ORDER_OCCUPY_ADJUST("订单占用调整"),
    ORDER_RELEASE("订单释放"),
    OUTBOUND("出库扣减"),
    RETURN_INBOUND("退货入库");

    private final String text;

    InventoryFlowTypeEnum(String text) {
        this.text = text;
    }

    public String getText() {
        return text;
    }
}

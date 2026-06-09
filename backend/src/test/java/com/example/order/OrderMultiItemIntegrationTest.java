package com.example.order;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MvcResult;

import java.util.List;
import java.util.Map;

import static org.hamcrest.Matchers.nullValue;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@DisplayName("多明细订单集成测试")
class OrderMultiItemIntegrationTest extends BaseIntegrationTest {

    private long createMultiItemOrder(long firstProductId, int firstQuantity, long secondProductId, int secondQuantity) throws Exception {
        MvcResult result = mockMvc.perform(userPost("/api/orders", Map.of(
                        "items", List.of(
                                Map.of("productId", firstProductId, "quantity", firstQuantity),
                                Map.of("productId", secondProductId, "quantity", secondQuantity)
                        ),
                        "address", "多明细订单测试地址"
                )))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andReturn();

        Map<String, Object> response = objectMapper.readValue(result.getResponse().getContentAsString(), Map.class);
        Map<String, Object> data = (Map<String, Object>) response.get("data");
        return ((Number) data.get("id")).longValue();
    }

    private void expectInventory(long productId, int actualStock, int occupiedStock, int availableStock) throws Exception {
        mockMvc.perform(adminGet("/api/inventory?productId=" + productId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data.records.length()").value(1))
                .andExpect(jsonPath("$.data.records[0].actualStock").value(actualStock))
                .andExpect(jsonPath("$.data.records[0].occupiedStock").value(occupiedStock))
                .andExpect(jsonPath("$.data.records[0].availableStock").value(availableStock));
    }

    @Test
    @DisplayName("创建多明细订单会保存商品快照、汇总金额并按角色脱敏成本")
    void should_create_multi_item_order_with_snapshots_and_cost_permission() throws Exception {
        long orderId = createMultiItemOrder(1, 2, 2, 1);

        mockMvc.perform(userGet("/api/orders/" + orderId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data.productId").value(1))
                .andExpect(jsonPath("$.data.productNameSnapshot").value("商品A - 无线鼠标"))
                .andExpect(jsonPath("$.data.quantity").value(3))
                .andExpect(jsonPath("$.data.totalAmount").value(338.80))
                .andExpect(jsonPath("$.data.itemCount").value(2))
                .andExpect(jsonPath("$.data.items[0].productNoSnapshot").value("PRD-0001"))
                .andExpect(jsonPath("$.data.items[0].quantity").value(2))
                .andExpect(jsonPath("$.data.items[0].lineAmount").value(39.80))
                .andExpect(jsonPath("$.data.items[0].costPriceSnapshot").value(nullValue()))
                .andExpect(jsonPath("$.data.profitAmount").value(nullValue()));

        mockMvc.perform(adminGet("/api/orders/" + orderId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data.costPriceSnapshot").value(10.00))
                .andExpect(jsonPath("$.data.profitAmount").value(138.80))
                .andExpect(jsonPath("$.data.items[0].costPriceSnapshot").value(10.00))
                .andExpect(jsonPath("$.data.items[0].profitAmount").value(19.80))
                .andExpect(jsonPath("$.data.items[1].costPriceSnapshot").value(180.00))
                .andExpect(jsonPath("$.data.items[1].profitAmount").value(119.00));

        expectInventory(1, 100, 2, 98);
        expectInventory(2, 50, 1, 49);
    }

    @Test
    @DisplayName("修改待处理多明细订单会按商品差额调整占用库存")
    void should_adjust_inventory_when_multi_item_order_updated() throws Exception {
        long orderId = createMultiItemOrder(1, 2, 2, 1);

        mockMvc.perform(userPut("/api/orders/" + orderId, Map.of(
                        "items", List.of(
                                Map.of("productId", 1, "quantity", 1),
                                Map.of("productId", 3, "quantity", 2)
                        ),
                        "address", "多明细订单更新地址"
                )))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200));

        expectInventory(1, 100, 1, 99);
        expectInventory(2, 50, 0, 50);
        expectInventory(3, 20, 2, 18);

        mockMvc.perform(adminGet("/api/orders/" + orderId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.itemCount").value(2))
                .andExpect(jsonPath("$.data.quantity").value(3))
                .andExpect(jsonPath("$.data.totalAmount").value(217.90))
                .andExpect(jsonPath("$.data.items[1].productNoSnapshot").value("PRD-0003"));
    }

    @Test
    @DisplayName("完成多明细订单会分别扣减每个商品的实际库存并释放占用库存")
    void should_outbound_inventory_for_each_item_when_multi_item_order_completed() throws Exception {
        long orderId = createMultiItemOrder(1, 2, 2, 1);

        mockMvc.perform(adminPatch("/api/orders/" + orderId + "/status", Map.of("status", 1)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200));

        expectInventory(1, 98, 0, 98);
        expectInventory(2, 49, 0, 49);
    }

    @Test
    @DisplayName("非首个明细引用商品时管理员也不可删除该商品")
    void should_reject_product_delete_when_product_is_referenced_by_order_item() throws Exception {
        createMultiItemOrder(1, 1, 3, 1);

        mockMvc.perform(adminDelete("/api/admin/products/3"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(409))
                .andExpect(jsonPath("$.message").value("该产品已被订单引用，无法删除"));
    }
}

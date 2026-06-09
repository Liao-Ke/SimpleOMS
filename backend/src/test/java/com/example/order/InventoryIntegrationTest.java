package com.example.order;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MvcResult;

import java.util.Map;

import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@DisplayName("库存三口径与流水集成测试")
class InventoryIntegrationTest extends BaseIntegrationTest {

    private long createOrder(long productId, int quantity) throws Exception {
        MvcResult result = mockMvc.perform(userPost("/api/orders", Map.of(
                        "productId", productId,
                        "quantity", quantity,
                        "address", "测试地址"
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

    private void expectProductStock(long productId, int stock) throws Exception {
        mockMvc.perform(adminGet("/api/admin/products/" + productId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data.stock").value(stock));
    }

    @Test
    @DisplayName("管理员可分页查看库存三口径，普通用户不可访问")
    void should_list_inventory_for_admin_only() throws Exception {
        mockMvc.perform(adminGet("/api/inventory?page=1&size=2"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data.records.length()").value(2))
                .andExpect(jsonPath("$.data.total").value(3));

        mockMvc.perform(userGet("/api/inventory"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value(403));
    }

    @Test
    @DisplayName("入库会增加实际库存和可用库存并生成流水")
    void should_inbound_inventory_and_create_flow() throws Exception {
        mockMvc.perform(adminPost("/api/inventory/inbound", Map.of(
                        "productId", 1,
                        "quantity", 5,
                        "remark", "测试入库"
                )))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data.actualStock").value(105))
                .andExpect(jsonPath("$.data.occupiedStock").value(0))
                .andExpect(jsonPath("$.data.availableStock").value(105));

        expectProductStock(1, 105);
        mockMvc.perform(adminGet("/api/inventory/flows?productId=1&flowType=INBOUND"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data.total").value(1))
                .andExpect(jsonPath("$.data.records[0].changeActualStock").value(5))
                .andExpect(jsonPath("$.data.records[0].changeAvailableStock").value(5));
    }

    @Test
    @DisplayName("库存调整按实际库存重算可用库存，且不能低于占用库存")
    void should_adjust_actual_stock_with_occupied_constraint() throws Exception {
        createOrder(1, 2);
        expectInventory(1, 100, 2, 98);

        mockMvc.perform(adminPost("/api/inventory/adjustments", Map.of(
                        "productId", 1,
                        "actualStock", 90,
                        "remark", "测试盘点"
                )))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data.actualStock").value(90))
                .andExpect(jsonPath("$.data.occupiedStock").value(2))
                .andExpect(jsonPath("$.data.availableStock").value(88));
        expectProductStock(1, 88);

        mockMvc.perform(adminPost("/api/inventory/adjustments", Map.of(
                        "productId", 1,
                        "actualStock", 1,
                        "remark", "非法盘点"
                )))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(409))
                .andExpect(jsonPath("$.message").value("实际库存不能小于占用库存"));
    }

    @Test
    @DisplayName("订单创建、改量和取消会维护占用库存、可用库存和流水")
    void should_track_order_occupy_adjust_and_release() throws Exception {
        long orderId = createOrder(1, 2);
        expectInventory(1, 100, 2, 98);

        mockMvc.perform(userPut("/api/orders/" + orderId, Map.of(
                        "quantity", 5,
                        "address", "更新地址"
                )))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200));
        expectInventory(1, 100, 5, 95);

        mockMvc.perform(adminPatch("/api/orders/" + orderId + "/status", Map.of("status", 2)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200));
        expectInventory(1, 100, 0, 100);

        mockMvc.perform(adminGet("/api/inventory/flows?productId=1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.total").value(3))
                .andExpect(jsonPath("$.data.records[0].flowType").value("ORDER_RELEASE"));
    }

    @Test
    @DisplayName("完成订单会扣减实际库存并释放占用库存")
    void should_outbound_inventory_when_order_completed() throws Exception {
        long orderId = createOrder(1, 2);

        mockMvc.perform(adminPatch("/api/orders/" + orderId + "/status", Map.of("status", 1)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200));

        expectInventory(1, 98, 0, 98);
        expectProductStock(1, 98);
        mockMvc.perform(adminGet("/api/inventory/flows?productId=1&flowType=OUTBOUND"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.total").value(1))
                .andExpect(jsonPath("$.data.records[0].changeActualStock").value(-2))
                .andExpect(jsonPath("$.data.records[0].changeOccupiedStock").value(-2))
                .andExpect(jsonPath("$.data.records[0].changeAvailableStock").value(0));
    }

    @Test
    @DisplayName("管理员编辑商品可用库存会同步库存三口径并写调整流水")
    void should_sync_admin_product_stock_edit_to_inventory() throws Exception {
        mockMvc.perform(adminPut("/api/admin/products/1", Map.of("stock", 80)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data.stock").value(80));

        expectInventory(1, 80, 0, 80);
        mockMvc.perform(adminGet("/api/inventory/flows?productId=1&flowType=ADJUSTMENT"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.total").value(1))
                .andExpect(jsonPath("$.data.records[0].changeActualStock").value(-20))
                .andExpect(jsonPath("$.data.records[0].changeAvailableStock").value(-20));
    }
}

package com.example.order;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MvcResult;

import java.util.List;
import java.util.Map;

import static org.hamcrest.Matchers.nullValue;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@DisplayName("订单价格优惠集成测试")
class OrderPricingIntegrationTest extends BaseIntegrationTest {

    private long extractOrderId(MvcResult result) throws Exception {
        Map<String, Object> response = objectMapper.readValue(result.getResponse().getContentAsString(), Map.class);
        Map<String, Object> data = (Map<String, Object>) response.get("data");
        return ((Number) data.get("id")).longValue();
    }

    @Test
    @DisplayName("多明细订单支持商品折扣和订单级优惠分摊")
    void should_calculate_item_discount_and_order_discount_allocation() throws Exception {
        MvcResult result = mockMvc.perform(userPost("/api/orders", Map.of(
                        "items", List.of(
                                Map.of("productId", 1, "quantity", 2, "discount", 0.90),
                                Map.of("productId", 2, "quantity", 1, "discount", 0.80)
                        ),
                        "orderDiscountAmount", 10.00
                )))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andReturn();
        long orderId = extractOrderId(result);

        mockMvc.perform(userGet("/api/orders/" + orderId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data.originalAmount").value(338.80))
                .andExpect(jsonPath("$.data.productDiscountAmount").value(63.78))
                .andExpect(jsonPath("$.data.orderDiscountAmount").value(10.00))
                .andExpect(jsonPath("$.data.totalAmount").value(265.02))
                .andExpect(jsonPath("$.data.concessionAmount").value(73.78))
                .andExpect(jsonPath("$.data.concessionRate").value(0.2178))
                .andExpect(jsonPath("$.data.items[0].discount").value(0.90))
                .andExpect(jsonPath("$.data.items[0].originalAmount").value(39.80))
                .andExpect(jsonPath("$.data.items[0].productDiscountAmount").value(3.98))
                .andExpect(jsonPath("$.data.items[0].orderDiscountAmount").value(1.30))
                .andExpect(jsonPath("$.data.items[0].lineAmount").value(34.52))
                .andExpect(jsonPath("$.data.items[0].costPriceSnapshot").value(nullValue()))
                .andExpect(jsonPath("$.data.items[1].orderDiscountAmount").value(8.70))
                .andExpect(jsonPath("$.data.items[1].lineAmount").value(230.50));

        mockMvc.perform(adminGet("/api/orders/" + orderId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.profitAmount").value(65.02))
                .andExpect(jsonPath("$.data.items[0].profitAmount").value(14.52))
                .andExpect(jsonPath("$.data.items[1].profitAmount").value(50.50));
    }

    @Test
    @DisplayName("不可优惠商品不能设置商品折扣")
    void should_reject_item_discount_when_product_disallows_discount() throws Exception {
        mockMvc.perform(userPost("/api/orders", Map.of(
                        "items", List.of(Map.of("productId", 3, "quantity", 1, "discount", 0.90))
                )))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(400))
                .andExpect(jsonPath("$.message").value("该商品不允许优惠"));
    }

    @Test
    @DisplayName("没有可优惠商品时不能设置订单级优惠")
    void should_reject_order_discount_without_eligible_items() throws Exception {
        mockMvc.perform(userPost("/api/orders", Map.of(
                        "items", List.of(Map.of("productId", 3, "quantity", 1)),
                        "orderDiscountAmount", 1.00
                )))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(400))
                .andExpect(jsonPath("$.message").value("订单中不存在可优惠商品，不能设置订单优惠"));
    }

    @Test
    @DisplayName("仅调整订单优惠时沿用订单明细快照价格")
    void should_keep_snapshot_price_when_only_order_discount_changes() throws Exception {
        MvcResult result = mockMvc.perform(userPost("/api/orders", Map.of(
                        "items", List.of(Map.of("productId", 1, "quantity", 1, "discount", 0.90)),
                        "orderDiscountAmount", 1.00
                )))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andReturn();
        long orderId = extractOrderId(result);

        mockMvc.perform(adminPut("/api/admin/products/1", Map.of("price", 199.00)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200));

        mockMvc.perform(userPut("/api/orders/" + orderId, Map.of("orderDiscountAmount", 2.00)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200));

        mockMvc.perform(userGet("/api/orders/" + orderId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data.originalAmount").value(19.90))
                .andExpect(jsonPath("$.data.productDiscountAmount").value(1.99))
                .andExpect(jsonPath("$.data.orderDiscountAmount").value(2.00))
                .andExpect(jsonPath("$.data.totalAmount").value(15.91))
                .andExpect(jsonPath("$.data.items[0].unitPrice").value(19.90))
                .andExpect(jsonPath("$.data.items[0].lineAmount").value(15.91));
    }
}

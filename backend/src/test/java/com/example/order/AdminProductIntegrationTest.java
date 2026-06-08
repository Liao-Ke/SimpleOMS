package com.example.order;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MvcResult;

import java.util.Map;

import static org.hamcrest.Matchers.everyItem;
import static org.hamcrest.Matchers.nullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@DisplayName("管理员产品管理集成测试")
class AdminProductIntegrationTest extends BaseIntegrationTest {

    private long extractDataId(MvcResult result) throws Exception {
        Map<String, Object> response = objectMapper.readValue(result.getResponse().getContentAsString(), Map.class);
        Map<String, Object> data = (Map<String, Object>) response.get("data");
        return ((Number) data.get("id")).longValue();
    }

    @Test
    @DisplayName("GET /api/admin/products 分页查询产品列表")
    void should_list_products_with_pagination() throws Exception {
        mockMvc.perform(adminGet("/api/admin/products?page=1&size=2"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data.records.length()").value(2))
                .andExpect(jsonPath("$.data.total").value(3))
                .andExpect(jsonPath("$.data.pages").value(2))
                .andExpect(jsonPath("$.data.current").value(1));
    }

    @Test
    @DisplayName("GET /api/admin/products 非法分页参数回落到默认值")
    void should_fallback_to_default_pagination_when_product_page_invalid() throws Exception {
        mockMvc.perform(adminGet("/api/admin/products?page=0&size=0"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data.current").value(1))
                .andExpect(jsonPath("$.data.size").value(10));
    }

    @Test
    @DisplayName("GET /api/admin/products?keyword= 模糊搜索产品")
    void should_search_products_by_keyword() throws Exception {
        mockMvc.perform(adminGet("/api/admin/products?keyword=鼠标"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data.records.length()").value(1))
                .andExpect(jsonPath("$.data.records[0].name").value("商品A - 无线鼠标"));
    }

    @Test
    @DisplayName("GET /api/admin/products?keyword= 搜索不匹配关键字返回空")
    void should_return_empty_when_keyword_no_match() throws Exception {
        mockMvc.perform(adminGet("/api/admin/products?keyword=nonexistent_xyz"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data.records.length()").value(0))
                .andExpect(jsonPath("$.data.total").value(0));
    }

    @Test
    @DisplayName("GET /api/admin/products/{id} 查询产品详情")
    void should_get_product_by_id() throws Exception {
        mockMvc.perform(adminGet("/api/admin/products/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data.id").value(1))
                .andExpect(jsonPath("$.data.productNo").value("PRD-0001"))
                .andExpect(jsonPath("$.data.name").value("商品A - 无线鼠标"))
                .andExpect(jsonPath("$.data.category").value("办公外设"))
                .andExpect(jsonPath("$.data.spec").value("静音 2.4G"))
                .andExpect(jsonPath("$.data.unit").value("个"))
                .andExpect(jsonPath("$.data.costPrice").value(10.00))
                .andExpect(jsonPath("$.data.warningStock").value(10))
                .andExpect(jsonPath("$.data.discountAllowed").value(true))
                .andExpect(jsonPath("$.data.defaultDiscount").value(1.00))
                .andExpect(jsonPath("$.data.status").value("ON_SALE"));
    }

    @Test
    @DisplayName("GET /api/admin/products/{id} 不存在的产品返回 404")
    void should_return_404_when_product_not_exists() throws Exception {
        mockMvc.perform(adminGet("/api/admin/products/9999"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(404))
                .andExpect(jsonPath("$.message").value("产品不存在"));
    }

    @Test
    @DisplayName("POST /api/admin/products 新增产品")
    void should_create_product_successfully() throws Exception {
        String body = "{\"productNo\":\"PRD-TEST\",\"name\":\"测试产品\",\"category\":\"测试分类\",\"spec\":\"标准版\",\"unit\":\"件\",\"price\":88.00,\"costPrice\":40.00,\"description\":\"测试描述\",\"stock\":50,\"warningStock\":5,\"discountAllowed\":false,\"defaultDiscount\":1.00}";

        mockMvc.perform(post("/api/admin/products")
                        .header("satoken", loginAndGetToken("admin", "123456"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data.productNo").value("PRD-TEST"))
                .andExpect(jsonPath("$.data.name").value("测试产品"))
                .andExpect(jsonPath("$.data.price").value(88.00))
                .andExpect(jsonPath("$.data.costPrice").value(40.00))
                .andExpect(jsonPath("$.data.discountAllowed").value(false))
                .andExpect(jsonPath("$.data.stock").value(50));
    }

    @Test
    @DisplayName("POST /api/admin/products 缺少必填字段返回 400")
    void should_return_400_when_required_fields_missing() throws Exception {
        String body = "{\"price\":88.00}";

        mockMvc.perform(post("/api/admin/products")
                        .header("satoken", loginAndGetToken("admin", "123456"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(400));
    }

    @Test
    @DisplayName("PUT /api/admin/products/{id} 修改产品")
    void should_update_product_successfully() throws Exception {
        String body = "{\"name\":\"已更新的产品\",\"category\":\"更新分类\",\"spec\":\"升级版\",\"unit\":\"套\",\"price\":199.00,\"costPrice\":120.00,\"warningStock\":6,\"discountAllowed\":true,\"defaultDiscount\":0.95}";

        mockMvc.perform(put("/api/admin/products/1")
                        .header("satoken", loginAndGetToken("admin", "123456"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data.name").value("已更新的产品"))
                .andExpect(jsonPath("$.data.category").value("更新分类"))
                .andExpect(jsonPath("$.data.spec").value("升级版"))
                .andExpect(jsonPath("$.data.unit").value("套"))
                .andExpect(jsonPath("$.data.price").value(199.00))
                .andExpect(jsonPath("$.data.costPrice").value(120.00))
                .andExpect(jsonPath("$.data.defaultDiscount").value(0.95));
    }

    @Test
    @DisplayName("GET /api/products 普通商品下拉不返回成本价")
    void should_hide_cost_price_in_public_product_list() throws Exception {
        mockMvc.perform(userGet("/api/products"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data.length()").value(3))
                .andExpect(jsonPath("$.data[*].costPrice", everyItem(nullValue())))
                .andExpect(jsonPath("$.data[0].status").value("ON_SALE"));
    }

    @Test
    @DisplayName("PATCH /api/admin/products/{id}/status 下架商品后不可下单")
    void should_update_product_status_and_reject_order_creation() throws Exception {
        mockMvc.perform(patch("/api/admin/products/3/status")
                        .header("satoken", loginAndGetToken("admin", "123456"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"OFF_SALE\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data.status").value("OFF_SALE"));

        mockMvc.perform(userGet("/api/products"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(2));

        mockMvc.perform(userPost("/api/orders", Map.of("productId", 3, "quantity", 1)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(409))
                .andExpect(jsonPath("$.message").value("商品当前不可下单"));
    }

    @Test
    @DisplayName("订单保存商品成本快照且仅管理员可见利润")
    void should_snapshot_product_cost_and_only_admin_can_view_profit() throws Exception {
        MvcResult result = mockMvc.perform(userPost("/api/orders", Map.of("productId", 1, "quantity", 2)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andReturn();
        long orderId = extractDataId(result);

        mockMvc.perform(userGet("/api/orders/" + orderId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.productNoSnapshot").value("PRD-0001"))
                .andExpect(jsonPath("$.data.productNameSnapshot").value("商品A - 无线鼠标"))
                .andExpect(jsonPath("$.data.productSpecSnapshot").value("静音 2.4G"))
                .andExpect(jsonPath("$.data.productUnitSnapshot").value("个"))
                .andExpect(jsonPath("$.data.costPriceSnapshot").value(nullValue()))
                .andExpect(jsonPath("$.data.profitAmount").value(nullValue()));

        mockMvc.perform(adminGet("/api/orders/" + orderId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.costPriceSnapshot").value(10.00))
                .andExpect(jsonPath("$.data.profitAmount").value(19.80));
    }

    @Test
    @DisplayName("PUT /api/admin/products/{id} 修改不存在的产品返回 404")
    void should_return_404_when_updating_non_existent_product() throws Exception {
        String body = "{\"name\":\"不存在\"}";

        mockMvc.perform(put("/api/admin/products/9999")
                        .header("satoken", loginAndGetToken("admin", "123456"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(404));
    }

    @Test
    @DisplayName("DELETE /api/admin/products/{id} 删除产品")
    void should_delete_product_successfully() throws Exception {
        mockMvc.perform(delete("/api/admin/products/3")
                        .header("satoken", loginAndGetToken("admin", "123456")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200));
    }

    @Test
    @DisplayName("DELETE /api/admin/products/{id} 删除不存在的产品返回 404")
    void should_return_404_when_deleting_non_existent_product() throws Exception {
        mockMvc.perform(delete("/api/admin/products/9999")
                        .header("satoken", loginAndGetToken("admin", "123456")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(404));
    }

    @Test
    @DisplayName("DELETE /api/admin/products/{id} 被订单引用的产品返回 409")
    void should_return_409_when_deleting_referenced_product() throws Exception {
        String token = loginAndGetToken("user1", "123456");

        mockMvc.perform(post("/api/orders")
                        .header("satoken", token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"productId\":1,\"quantity\":1}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200));

        mockMvc.perform(delete("/api/admin/products/1")
                        .header("satoken", loginAndGetToken("admin", "123456")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(409))
                .andExpect(jsonPath("$.message").value("该产品已被订单引用，无法删除"));
    }

    @Test
    @DisplayName("user1 访问 /api/admin/products 返回 403")
    void should_return_403_when_user_accesses_admin_products() throws Exception {
        mockMvc.perform(userGet("/api/admin/products"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value(403));
    }
}

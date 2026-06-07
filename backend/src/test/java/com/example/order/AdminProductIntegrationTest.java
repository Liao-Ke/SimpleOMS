package com.example.order;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@DisplayName("管理员产品管理集成测试")
class AdminProductIntegrationTest extends BaseIntegrationTest {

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
                .andExpect(jsonPath("$.data.name").value("商品A - 无线鼠标"));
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
        String body = "{\"name\":\"测试产品\",\"price\":88.00,\"description\":\"测试描述\",\"stock\":50}";

        mockMvc.perform(post("/api/admin/products")
                        .header("satoken", loginAndGetToken("admin", "123456"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data.name").value("测试产品"))
                .andExpect(jsonPath("$.data.price").value(88.00))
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
        String body = "{\"name\":\"已更新的产品\",\"price\":199.00}";

        mockMvc.perform(put("/api/admin/products/1")
                        .header("satoken", loginAndGetToken("admin", "123456"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data.name").value("已更新的产品"))
                .andExpect(jsonPath("$.data.price").value(199.00));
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

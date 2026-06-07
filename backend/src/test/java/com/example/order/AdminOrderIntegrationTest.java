package com.example.order;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MvcResult;

import java.util.Map;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@DisplayName("管理员订单操作集成测试")
class AdminOrderIntegrationTest extends BaseIntegrationTest {

    @Autowired
    private ObjectMapper objectMapper;

    private long createTestOrder() throws Exception {
        String token = loginAndGetToken("user1", "123456");
        MvcResult result = mockMvc.perform(post("/api/orders")
                        .header("satoken", token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"productId\":1,\"quantity\":2,\"address\":\"测试地址\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andReturn();

        Map<String, Object> response = objectMapper.readValue(
                result.getResponse().getContentAsString(), Map.class);
        Map<String, Object> data = (Map<String, Object>) response.get("data");
        return ((Number) data.get("id")).longValue();
    }

    @Test
    @DisplayName("admin 可查看所有用户订单（无 userId 过滤）")
    void should_admin_see_all_orders() throws Exception {
        createTestOrder();
        createTestOrder();

        mockMvc.perform(adminGet("/api/orders?page=1&size=10"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data.total").value(2));
    }

    @Test
    @DisplayName("user1 只能查看自己的订单")
    void should_user_only_see_own_orders() throws Exception {
        createTestOrder();
        createTestOrder();

        mockMvc.perform(userGet("/api/orders?page=1&size=10"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data.total").value(2));
    }

    @Test
    @DisplayName("admin 可按 userId 筛选订单")
    void should_admin_filter_orders_by_user_id() throws Exception {
        createTestOrder();

        mockMvc.perform(adminGet("/api/orders?page=1&size=10&userId=2"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data.total").value(1));
    }

    @Test
    @DisplayName("admin 可按 username 筛选订单")
    void should_admin_filter_orders_by_username() throws Exception {
        createTestOrder();

        mockMvc.perform(adminGet("/api/orders?page=1&size=10&username=user1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data.total").value(1));
    }

    @Test
    @DisplayName("admin 可查看任意订单详情")
    void should_admin_view_any_order_detail() throws Exception {
        long orderId = createTestOrder();

        mockMvc.perform(adminGet("/api/orders/" + orderId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data.id").value(orderId));
    }

    @Test
    @DisplayName("admin 可完成他人待处理订单")
    void should_admin_complete_others_pending_order() throws Exception {
        long orderId = createTestOrder();

        mockMvc.perform(patch("/api/orders/" + orderId + "/status")
                        .header("satoken", loginAndGetToken("admin", "123456"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":1}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.message").value("订单状态已更新为已完成"));
    }

    @Test
    @DisplayName("admin 可取消他人待处理订单")
    void should_admin_cancel_others_pending_order() throws Exception {
        long orderId = createTestOrder();

        mockMvc.perform(patch("/api/orders/" + orderId + "/status")
                        .header("satoken", loginAndGetToken("admin", "123456"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":2}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.message").value("订单状态已更新为已取消"));
    }

    @Test
    @DisplayName("admin 可删除他人待处理订单")
    void should_admin_delete_others_pending_order() throws Exception {
        long orderId = createTestOrder();

        mockMvc.perform(delete("/api/orders/" + orderId)
                        .header("satoken", loginAndGetToken("admin", "123456")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200));
    }

    @Test
    @DisplayName("admin 可删除他人已取消订单")
    void should_admin_delete_others_cancelled_order() throws Exception {
        long orderId = createTestOrder();

        String token = loginAndGetToken("admin", "123456");
        mockMvc.perform(patch("/api/orders/" + orderId + "/status")
                .header("satoken", token)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"status\":2}"));

        mockMvc.perform(delete("/api/orders/" + orderId)
                        .header("satoken", token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200));
    }

    @Test
    @DisplayName("已完成订单不可变更状态")
    void should_not_change_status_of_completed_order() throws Exception {
        long orderId = createTestOrder();

        String token = loginAndGetToken("admin", "123456");
        mockMvc.perform(patch("/api/orders/" + orderId + "/status")
                .header("satoken", token)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"status\":1}"));

        mockMvc.perform(patch("/api/orders/" + orderId + "/status")
                        .header("satoken", token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":2}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(409));
    }

    @Test
    @DisplayName("无效状态值返回 400")
    void should_return_400_for_invalid_status() throws Exception {
        long orderId = createTestOrder();

        mockMvc.perform(patch("/api/orders/" + orderId + "/status")
                        .header("satoken", loginAndGetToken("admin", "123456"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":99}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(400));
    }

    @Test
    @DisplayName("已完成订单不可删除")
    void should_not_delete_completed_order() throws Exception {
        long orderId = createTestOrder();

        String token = loginAndGetToken("admin", "123456");
        mockMvc.perform(patch("/api/orders/" + orderId + "/status")
                .header("satoken", token)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"status\":1}"));

        mockMvc.perform(delete("/api/orders/" + orderId)
                        .header("satoken", token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(409));
    }

    @Test
    @DisplayName("不存在的订单返回 404")
    void should_return_404_for_non_existent_order() throws Exception {
        mockMvc.perform(adminGet("/api/orders/9999"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(404));
    }

    @Test
    @DisplayName("未登录访问 /api/orders 返回 401")
    void should_return_401_when_unauthenticated() throws Exception {
        mockMvc.perform(get("/api/orders"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value(401));
    }
}

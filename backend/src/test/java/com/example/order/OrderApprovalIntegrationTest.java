package com.example.order;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MvcResult;

import java.util.List;
import java.util.Map;

import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@DisplayName("订单优惠审批集成测试")
class OrderApprovalIntegrationTest extends BaseIntegrationTest {

    private long extractOrderId(MvcResult result) throws Exception {
        Map<String, Object> response = objectMapper.readValue(result.getResponse().getContentAsString(), Map.class);
        Map<String, Object> data = (Map<String, Object>) response.get("data");
        return ((Number) data.get("id")).longValue();
    }

    private long createHighConcessionOrder() throws Exception {
        MvcResult result = mockMvc.perform(userPost("/api/orders", Map.of(
                        "items", List.of(Map.of("productId", 1, "quantity", 1, "discount", 0.70))
                )))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andReturn();
        return extractOrderId(result);
    }

    @Test
    @DisplayName("总让利超过基础阈值时自动进入待审批并阻止完成")
    void should_require_approval_when_concession_rate_exceeds_threshold() throws Exception {
        long orderId = createHighConcessionOrder();

        mockMvc.perform(userGet("/api/orders/" + orderId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data.approvalStatus").value(1))
                .andExpect(jsonPath("$.data.approvalStatusText").value("待审批"))
                .andExpect(jsonPath("$.data.approvalReason").value("总让利比例超过当前基础阈值 20.00%"));

        mockMvc.perform(userPatch("/api/orders/" + orderId + "/status", Map.of("status", 1)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(409))
                .andExpect(jsonPath("$.message").value("订单优惠待审批，审批通过后才能完成订单"));
    }

    @Test
    @DisplayName("管理员审批通过后订单可完成")
    void should_allow_complete_after_admin_approval() throws Exception {
        long orderId = createHighConcessionOrder();

        mockMvc.perform(adminPatch("/api/orders/" + orderId + "/approval", Map.of(
                        "action", "APPROVE",
                        "remark", "同意优惠"
                )))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.message").value("订单审批已通过"));

        mockMvc.perform(userPatch("/api/orders/" + orderId + "/status", Map.of("status", 1)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200));

        mockMvc.perform(adminGet("/api/orders/" + orderId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value(1))
                .andExpect(jsonPath("$.data.approvalStatus").value(2))
                .andExpect(jsonPath("$.data.approvalOperatorUsername").value("admin"))
                .andExpect(jsonPath("$.data.approvalRemark").value("同意优惠"));
    }

    @Test
    @DisplayName("管理员拒绝后订单不可完成")
    void should_reject_complete_after_admin_rejection() throws Exception {
        long orderId = createHighConcessionOrder();

        mockMvc.perform(adminPatch("/api/orders/" + orderId + "/approval", Map.of(
                        "action", "REJECT",
                        "remark", "让利过高"
                )))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.message").value("订单审批已拒绝"));

        mockMvc.perform(userPatch("/api/orders/" + orderId + "/status", Map.of("status", 1)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(409))
                .andExpect(jsonPath("$.message").value("订单优惠审批已拒绝，不能完成订单"));
    }
}

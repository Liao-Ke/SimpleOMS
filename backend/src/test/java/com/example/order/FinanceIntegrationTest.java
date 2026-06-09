package com.example.order;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MvcResult;

import java.util.List;
import java.util.Map;

import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@DisplayName("订单财务集成测试")
class FinanceIntegrationTest extends BaseIntegrationTest {

    private long extractOrderId(MvcResult result) throws Exception {
        Map<String, Object> response = objectMapper.readValue(result.getResponse().getContentAsString(), Map.class);
        Map<String, Object> data = (Map<String, Object>) response.get("data");
        return ((Number) data.get("id")).longValue();
    }

    private long createUserOrder() throws Exception {
        MvcResult result = mockMvc.perform(userPost("/api/orders", Map.of(
                        "items", List.of(Map.of("productId", 1, "quantity", 2))
                )))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andReturn();
        return extractOrderId(result);
    }

    @Test
    @DisplayName("管理员登记收款和退款后订单详情实时返回财务汇总")
    void should_record_payment_refund_and_update_order_finance_summary() throws Exception {
        long orderId = createUserOrder();

        mockMvc.perform(adminPost("/api/orders/" + orderId + "/payments", Map.of(
                        "amount", 30.00,
                        "paymentMethod", "BANK_TRANSFER",
                        "paymentNo", "PAY-FIN-001",
                        "remark", "首笔回款"
                )))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data.amount").value(30.00))
                .andExpect(jsonPath("$.data.paymentNo").value("PAY-FIN-001"));

        mockMvc.perform(userGet("/api/orders/" + orderId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data.totalAmount").value(39.80))
                .andExpect(jsonPath("$.data.receivedAmount").value(30.00))
                .andExpect(jsonPath("$.data.refundedAmount").value(0.00))
                .andExpect(jsonPath("$.data.netReceivedAmount").value(30.00))
                .andExpect(jsonPath("$.data.unpaidAmount").value(9.80))
                .andExpect(jsonPath("$.data.paymentStatus").value("PARTIAL"));

        mockMvc.perform(adminPost("/api/orders/" + orderId + "/refunds", Map.of(
                        "amount", 5.50,
                        "refundMethod", "BANK_TRANSFER",
                        "refundNo", "REF-FIN-001",
                        "reason", "售后退款"
                )))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data.amount").value(5.50))
                .andExpect(jsonPath("$.data.refundNo").value("REF-FIN-001"));

        mockMvc.perform(userGet("/api/orders/" + orderId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data.receivedAmount").value(30.00))
                .andExpect(jsonPath("$.data.refundedAmount").value(5.50))
                .andExpect(jsonPath("$.data.netReceivedAmount").value(24.50))
                .andExpect(jsonPath("$.data.unpaidAmount").value(15.30))
                .andExpect(jsonPath("$.data.paymentStatus").value("PARTIAL"));

        mockMvc.perform(userGet("/api/orders/" + orderId + "/payments"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data[0].paymentNo").value("PAY-FIN-001"));

        mockMvc.perform(userGet("/api/orders/" + orderId + "/refunds"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data[0].refundNo").value("REF-FIN-001"));
    }

    @Test
    @DisplayName("退款金额不能超过当前净收款金额")
    void should_reject_refund_amount_greater_than_net_received_amount() throws Exception {
        long orderId = createUserOrder();

        mockMvc.perform(adminPost("/api/orders/" + orderId + "/payments", Map.of(
                        "amount", 10.00,
                        "paymentMethod", "CASH",
                        "paymentNo", "PAY-FIN-002"
                )))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200));

        mockMvc.perform(adminPost("/api/orders/" + orderId + "/refunds", Map.of(
                        "amount", 10.01,
                        "refundMethod", "CASH",
                        "refundNo", "REF-FIN-002"
                )))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(409))
                .andExpect(jsonPath("$.message").value("退款金额不能超过当前净收款金额"));
    }

    @Test
    @DisplayName("收款和退款流水号不能重复登记")
    void should_reject_duplicated_payment_and_refund_no() throws Exception {
        long orderId = createUserOrder();

        mockMvc.perform(adminPost("/api/orders/" + orderId + "/payments", Map.of(
                        "amount", 12.00,
                        "paymentMethod", "WECHAT",
                        "paymentNo", "PAY-FIN-003"
                )))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200));

        mockMvc.perform(adminPost("/api/orders/" + orderId + "/payments", Map.of(
                        "amount", 1.00,
                        "paymentMethod", "WECHAT",
                        "paymentNo", "PAY-FIN-003"
                )))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(409))
                .andExpect(jsonPath("$.message").value("收款流水号已存在"));

        mockMvc.perform(adminPost("/api/orders/" + orderId + "/refunds", Map.of(
                        "amount", 1.00,
                        "refundMethod", "WECHAT",
                        "refundNo", "REF-FIN-003"
                )))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200));

        mockMvc.perform(adminPost("/api/orders/" + orderId + "/refunds", Map.of(
                        "amount", 1.00,
                        "refundMethod", "WECHAT",
                        "refundNo", "REF-FIN-003"
                )))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(409))
                .andExpect(jsonPath("$.message").value("退款流水号已存在"));
    }

    @Test
    @DisplayName("普通用户不能登记收款退款或查看应收列表")
    void should_restrict_finance_write_and_receivable_list_to_admin() throws Exception {
        long orderId = createUserOrder();

        mockMvc.perform(userPost("/api/orders/" + orderId + "/payments", Map.of(
                        "amount", 1.00,
                        "paymentMethod", "CASH"
                )))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value(403));

        mockMvc.perform(userPost("/api/orders/" + orderId + "/refunds", Map.of(
                        "amount", 1.00,
                        "refundMethod", "CASH"
                )))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value(403));

        mockMvc.perform(userGet("/api/receivables"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value(403));
    }

    @Test
    @DisplayName("管理员可查看应收汇总列表")
    void should_list_receivables_for_admin() throws Exception {
        long orderId = createUserOrder();

        mockMvc.perform(adminPost("/api/orders/" + orderId + "/payments", Map.of(
                        "amount", 39.80,
                        "paymentMethod", "ALIPAY",
                        "paymentNo", "PAY-FIN-004"
                )))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200));

        mockMvc.perform(adminGet("/api/receivables"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data.records[0].orderId").value(orderId))
                .andExpect(jsonPath("$.data.records[0].orderStatus").value(0))
                .andExpect(jsonPath("$.data.records[0].receivedAmount").value(39.80))
                .andExpect(jsonPath("$.data.records[0].unpaidAmount").value(0.00))
                .andExpect(jsonPath("$.data.records[0].paymentStatus").value("PAID"));
    }
}

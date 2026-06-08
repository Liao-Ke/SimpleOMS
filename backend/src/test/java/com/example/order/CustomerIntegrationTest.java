package com.example.order;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MvcResult;

import java.util.Map;

import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@DisplayName("客户与地址集成测试")
class CustomerIntegrationTest extends BaseIntegrationTest {

    private long extractDataId(MvcResult result) throws Exception {
        Map<String, Object> response = objectMapper.readValue(result.getResponse().getContentAsString(), Map.class);
        Map<String, Object> data = (Map<String, Object>) response.get("data");
        return ((Number) data.get("id")).longValue();
    }

    private long createCustomerForOwner(long ownerUserId, String name) throws Exception {
        Map<String, Object> body = Map.of(
                "name", name,
                "contactName", "张三",
                "contactPhone", "13800000000",
                "level", "重点",
                "source", "线索",
                "region", "华东",
                "ownerUserId", ownerUserId
        );

        MvcResult result = mockMvc.perform(adminPost("/api/customers", body))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andReturn();
        return extractDataId(result);
    }

    private long createAddress(long customerId, String receiverName, boolean defaultFlag) throws Exception {
        Map<String, Object> body = Map.of(
                "receiverName", receiverName,
                "receiverPhone", "13900000000",
                "province", "浙江省",
                "city", "杭州市",
                "district", "西湖区",
                "detailAddress", "文三路 100 号",
                "defaultFlag", defaultFlag
        );

        MvcResult result = mockMvc.perform(adminPost("/api/customers/%d/addresses".formatted(customerId), body))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andReturn();
        return extractDataId(result);
    }

    @Test
    @DisplayName("POST /api/customers 管理员创建客户并记录负责人日志")
    void should_create_customer_and_owner_log() throws Exception {
        Map<String, Object> body = Map.of(
                "name", "杭州星河贸易",
                "contactName", "李四",
                "contactPhone", "13811112222",
                "level", "VIP",
                "source", "展会",
                "region", "浙江杭州",
                "ownerUserId", 2,
                "remark", "重点跟进"
        );

        mockMvc.perform(adminPost("/api/customers", body))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data.customerNo").exists())
                .andExpect(jsonPath("$.data.name").value("杭州星河贸易"))
                .andExpect(jsonPath("$.data.ownerUserId").value(2))
                .andExpect(jsonPath("$.data.status").value("ACTIVE"))
                .andExpect(jsonPath("$.data.ownerLogs.length()").value(1))
                .andExpect(jsonPath("$.data.ownerLogs[0].actionType").value("ASSIGN"))
                .andExpect(jsonPath("$.data.ownerLogs[0].toOwnerUserId").value(2));
    }

    @Test
    @DisplayName("普通用户只能查看自己负责的客户")
    void should_limit_customer_scope_for_normal_user() throws Exception {
        long ownCustomerId = createCustomerForOwner(2, "自有客户");
        createCustomerForOwner(1, "管理员客户");

        mockMvc.perform(userGet("/api/customers?page=1&size=10"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data.total").value(1))
                .andExpect(jsonPath("$.data.records[0].id").value((int) ownCustomerId));

        mockMvc.perform(userGet("/api/customers/%d".formatted(ownCustomerId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data.name").value("自有客户"));
    }

    @Test
    @DisplayName("普通用户不能为其他负责人创建客户")
    void should_reject_customer_creation_for_other_owner() throws Exception {
        Map<String, Object> body = Map.of(
                "name", "越权客户",
                "contactName", "王五",
                "contactPhone", "13822223333",
                "ownerUserId", 1
        );

        mockMvc.perform(userPost("/api/customers", body))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(403))
                .andExpect(jsonPath("$.message").value("普通用户不能为其他人创建客户"));
    }

    @Test
    @DisplayName("PATCH /api/customers/{id}/owner 管理员转移客户负责人")
    void should_transfer_customer_owner() throws Exception {
        long customerId = createCustomerForOwner(2, "待转移客户");

        mockMvc.perform(adminPatch("/api/customers/%d/owner".formatted(customerId),
                        Map.of("ownerUserId", 1, "remark", "人员调整")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data.ownerUserId").value(1));

        mockMvc.perform(userGet("/api/customers/%d".formatted(customerId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(403))
                .andExpect(jsonPath("$.message").value("无权访问该客户"));

        mockMvc.perform(adminGet("/api/customers/%d".formatted(customerId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.ownerLogs[0].actionType").value("TRANSFER"))
                .andExpect(jsonPath("$.data.ownerLogs[0].fromOwnerUserId").value(2))
                .andExpect(jsonPath("$.data.ownerLogs[0].toOwnerUserId").value(1));
    }

    @Test
    @DisplayName("客户地址默认规则保证最多一个默认地址")
    void should_keep_single_default_address() throws Exception {
        long customerId = createCustomerForOwner(2, "地址客户");
        long firstAddressId = createAddress(customerId, "默认收货人", false);
        long secondAddressId = createAddress(customerId, "备用收货人", true);

        mockMvc.perform(adminGet("/api/customers/%d/addresses".formatted(customerId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data.length()").value(2))
                .andExpect(jsonPath("$.data[0].id").value((int) secondAddressId))
                .andExpect(jsonPath("$.data[0].defaultFlag").value(true))
                .andExpect(jsonPath("$.data[1].id").value((int) firstAddressId))
                .andExpect(jsonPath("$.data[1].defaultFlag").value(false));

        mockMvc.perform(adminPatch("/api/customers/%d/addresses/%d/default".formatted(customerId, firstAddressId),
                        Map.of()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data.defaultFlag").value(true));

        mockMvc.perform(adminGet("/api/customers/%d/addresses".formatted(customerId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].id").value((int) firstAddressId))
                .andExpect(jsonPath("$.data[0].defaultFlag").value(true))
                .andExpect(jsonPath("$.data[1].id").value((int) secondAddressId))
                .andExpect(jsonPath("$.data[1].defaultFlag").value(false));
    }

    @Test
    @DisplayName("POST /api/orders 使用客户地址创建订单并保存地址快照")
    void should_create_order_with_customer_address_snapshot() throws Exception {
        long customerId = createCustomerForOwner(2, "订单客户");
        long addressId = createAddress(customerId, "订单收货人", true);
        Map<String, Object> body = Map.of(
                "productId", 1,
                "quantity", 1,
                "customerId", customerId,
                "customerAddressId", addressId
        );

        MvcResult result = mockMvc.perform(userPost("/api/orders", body))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andReturn();
        long orderId = extractDataId(result);

        mockMvc.perform(userGet("/api/orders/%d".formatted(orderId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data.customerId").value((int) customerId))
                .andExpect(jsonPath("$.data.customerAddressId").value((int) addressId))
                .andExpect(jsonPath("$.data.ownerUserId").value(2))
                .andExpect(jsonPath("$.data.customerNameSnapshot").value("订单客户"))
                .andExpect(jsonPath("$.data.customerContactNameSnapshot").value("张三"))
                .andExpect(jsonPath("$.data.addressSnapshot").value("浙江省 杭州市 西湖区 文三路 100 号，收货人：订单收货人，电话：13900000000"));
    }

    @Test
    @DisplayName("普通用户不能使用非本人负责客户创建订单")
    void should_reject_order_creation_with_customer_out_of_scope() throws Exception {
        long customerId = createCustomerForOwner(1, "非本人客户");
        long addressId = createAddress(customerId, "管理员客户收货人", true);
        Map<String, Object> body = Map.of(
                "productId", 1,
                "quantity", 1,
                "customerId", customerId,
                "customerAddressId", addressId
        );

        mockMvc.perform(userPost("/api/orders", body))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(403))
                .andExpect(jsonPath("$.message").value("无权使用该客户创建订单"));
    }
}

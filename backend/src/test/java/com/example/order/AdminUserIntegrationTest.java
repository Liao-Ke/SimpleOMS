package com.example.order;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@DisplayName("管理员用户管理集成测试")
class AdminUserIntegrationTest extends BaseIntegrationTest {

    @Test
    @DisplayName("GET /api/admin/users 分页查询用户列表")
    void should_list_users_with_pagination() throws Exception {
        mockMvc.perform(adminGet("/api/admin/users?page=1&size=10"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data.records.length()").value(2))
                .andExpect(jsonPath("$.data.records[0].updateTime").exists())
                .andExpect(jsonPath("$.data.total").value(2));
    }

    @Test
    @DisplayName("GET /api/admin/users 非法分页参数回落到默认值")
    void should_fallback_to_default_pagination_when_user_page_invalid() throws Exception {
        mockMvc.perform(adminGet("/api/admin/users?page=0&size=0"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data.current").value(1))
                .andExpect(jsonPath("$.data.size").value(10));
    }

    @Test
    @DisplayName("GET /api/admin/users?username= 按用户名筛选")
    void should_filter_users_by_username() throws Exception {
        mockMvc.perform(adminGet("/api/admin/users?username=admin"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data.records.length()").value(1))
                .andExpect(jsonPath("$.data.records[0].username").value("admin"));
    }

    @Test
    @DisplayName("GET /api/admin/users?role= 按角色筛选")
    void should_filter_users_by_role() throws Exception {
        mockMvc.perform(adminGet("/api/admin/users?role=ADMIN"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data.records.length()").value(1))
                .andExpect(jsonPath("$.data.records[0].role").value("ADMIN"));
    }

    @Test
    @DisplayName("GET /api/admin/users?role= 非法角色返回 400")
    void should_return_400_when_role_filter_invalid() throws Exception {
        mockMvc.perform(adminGet("/api/admin/users?role=INVALID"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(400))
                .andExpect(jsonPath("$.message").value("无效的用户角色"));
    }

    @Test
    @DisplayName("GET /api/admin/users?enabled= 按启用状态筛选")
    void should_filter_users_by_enabled() throws Exception {
        mockMvc.perform(adminGet("/api/admin/users?enabled=true"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data.total").value(2));
    }

    @Test
    @DisplayName("GET /api/admin/users 组合筛选条件")
    void should_filter_users_by_multiple_conditions() throws Exception {
        mockMvc.perform(adminGet("/api/admin/users?username=a&role=ADMIN&enabled=true"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data.records.length()").value(1))
                .andExpect(jsonPath("$.data.records[0].username").value("admin"));
    }

    @Test
    @DisplayName("POST /api/admin/users 新增用户")
    void should_create_user_successfully() throws Exception {
        String body = "{\"username\":\"newuser\",\"password\":\"123456\",\"role\":\"USER\"}";

        mockMvc.perform(post("/api/admin/users")
                        .header("satoken", loginAndGetToken("admin", "123456"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data.username").value("newuser"))
                .andExpect(jsonPath("$.data.role").value("USER"))
                .andExpect(jsonPath("$.data.enabled").value(true));
    }

    @Test
    @DisplayName("POST /api/admin/users 新增禁用用户")
    void should_create_disabled_user_successfully() throws Exception {
        String body = "{\"username\":\"disableduser\",\"password\":\"123456\",\"role\":\"USER\",\"enabled\":false}";

        mockMvc.perform(post("/api/admin/users")
                        .header("satoken", loginAndGetToken("admin", "123456"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data.username").value("disableduser"))
                .andExpect(jsonPath("$.data.enabled").value(false));
    }

    @Test
    @DisplayName("POST /api/admin/users 新增用户默认角色为 USER")
    void should_default_role_to_user_when_not_specified() throws Exception {
        String body = "{\"username\":\"newuser2\",\"password\":\"123456\"}";

        mockMvc.perform(post("/api/admin/users")
                        .header("satoken", loginAndGetToken("admin", "123456"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data.username").value("newuser2"))
                .andExpect(jsonPath("$.data.role").value("USER"));
    }

    @Test
    @DisplayName("POST /api/admin/users 用户名重复返回 409")
    void should_return_409_when_username_duplicate() throws Exception {
        String body = "{\"username\":\"user1\",\"password\":\"123456\"}";

        mockMvc.perform(post("/api/admin/users")
                        .header("satoken", loginAndGetToken("admin", "123456"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(409))
                .andExpect(jsonPath("$.message").value("用户名已存在"));
    }

    @Test
    @DisplayName("POST /api/admin/users 缺少必填字段返回 400")
    void should_return_400_when_required_fields_missing() throws Exception {
        String body = "{\"password\":\"123456\"}";

        mockMvc.perform(post("/api/admin/users")
                        .header("satoken", loginAndGetToken("admin", "123456"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(400));
    }

    @Test
    @DisplayName("PATCH /api/admin/users/{id}/enabled 停用用户")
    void should_disable_user_successfully() throws Exception {
        String body = "{\"enabled\":false}";

        mockMvc.perform(patch("/api/admin/users/2/enabled")
                        .header("satoken", loginAndGetToken("admin", "123456"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.message").value("账号已停用"));
    }

    @Test
    @DisplayName("PATCH /api/admin/users/{id}/enabled 启用用户")
    void should_enable_user_successfully() throws Exception {
        String disableBody = "{\"enabled\":false}";
        mockMvc.perform(patch("/api/admin/users/2/enabled")
                        .header("satoken", loginAndGetToken("admin", "123456"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(disableBody));

        String enableBody = "{\"enabled\":true}";
        mockMvc.perform(patch("/api/admin/users/2/enabled")
                        .header("satoken", loginAndGetToken("admin", "123456"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(enableBody))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.message").value("账号已启用"));
    }

    @Test
    @DisplayName("PATCH /api/admin/users/{id}/enabled 停用自身返回 403")
    void should_return_403_when_disabling_self() throws Exception {
        String body = "{\"enabled\":false}";

        mockMvc.perform(patch("/api/admin/users/1/enabled")
                        .header("satoken", loginAndGetToken("admin", "123456"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(403))
                .andExpect(jsonPath("$.message").value("不能停用自身账号"));
    }

    @Test
    @DisplayName("PATCH /api/admin/users/{id}/enabled 操作不存在的用户返回 404")
    void should_return_404_when_disabling_non_existent_user() throws Exception {
        String body = "{\"enabled\":false}";

        mockMvc.perform(patch("/api/admin/users/9999/enabled")
                        .header("satoken", loginAndGetToken("admin", "123456"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(404));
    }

    @Test
    @DisplayName("PATCH /api/admin/users/{id}/password 重置密码，新密码可登录")
    void should_reset_password_and_new_password_works() throws Exception {
        String body = "{\"newPassword\":\"newpassword123\"}";

        mockMvc.perform(patch("/api/admin/users/2/password")
                        .header("satoken", loginAndGetToken("admin", "123456"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200));

        String loginJson = "{\"username\":\"user1\",\"password\":\"newpassword123\"}";
        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(loginJson))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200));
    }

    @Test
    @DisplayName("PATCH /api/admin/users/{id}/password 重置不存在的用户返回 404")
    void should_return_404_when_resetting_password_of_non_existent_user() throws Exception {
        String body = "{\"newPassword\":\"newpassword123\"}";

        mockMvc.perform(patch("/api/admin/users/9999/password")
                        .header("satoken", loginAndGetToken("admin", "123456"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(404));
    }

    @Test
    @DisplayName("PATCH /api/admin/users/{id}/role 调整用户角色")
    void should_update_user_role_successfully() throws Exception {
        String body = "{\"role\":\"ADMIN\"}";

        mockMvc.perform(patch("/api/admin/users/2/role")
                        .header("satoken", loginAndGetToken("admin", "123456"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200));
    }

    @Test
    @DisplayName("PATCH /api/admin/users/{id}/role 修改不存在的用户返回 404")
    void should_return_404_when_updating_role_of_non_existent_user() throws Exception {
        String body = "{\"role\":\"ADMIN\"}";

        mockMvc.perform(patch("/api/admin/users/9999/role")
                        .header("satoken", loginAndGetToken("admin", "123456"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(404));
    }

    @Test
    @DisplayName("PATCH /api/admin/users/{id}/role 修改自身角色返回 403")
    void should_return_403_when_updating_own_role() throws Exception {
        String body = "{\"role\":\"USER\"}";

        mockMvc.perform(patch("/api/admin/users/1/role")
                        .header("satoken", loginAndGetToken("admin", "123456"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(403))
                .andExpect(jsonPath("$.message").value("不能修改自身角色"));
    }

    @Test
    @DisplayName("user1 访问 /api/admin/users 返回 403")
    void should_return_403_when_user_accesses_admin_users() throws Exception {
        mockMvc.perform(userGet("/api/admin/users"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value(403));
    }
}

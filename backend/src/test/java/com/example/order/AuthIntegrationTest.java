package com.example.order;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MvcResult;

import java.util.Map;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@DisplayName("认证接口集成测试")
class AuthIntegrationTest extends BaseIntegrationTest {

    @Nested
    @DisplayName("登录")
    class Login {

        @Test
        @DisplayName("admin 登录成功，响应包含 role=ADMIN 和 token")
        void should_login_successfully_and_return_admin_role() throws Exception {
            String loginJson = "{\"username\":\"admin\",\"password\":\"123456\"}";

            mockMvc.perform(post("/api/auth/login")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(loginJson))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.code").value(200))
                    .andExpect(jsonPath("$.data.token").isNotEmpty())
                    .andExpect(jsonPath("$.data.user.id").value(1))
                    .andExpect(jsonPath("$.data.user.username").value("admin"))
                    .andExpect(jsonPath("$.data.user.role").value("ADMIN"));
        }

        @Test
        @DisplayName("user1 登录成功，响应包含 role=USER")
        void should_login_successfully_and_return_user_role() throws Exception {
            String loginJson = "{\"username\":\"user1\",\"password\":\"123456\"}";

            mockMvc.perform(post("/api/auth/login")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(loginJson))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.code").value(200))
                    .andExpect(jsonPath("$.data.token").isNotEmpty())
                    .andExpect(jsonPath("$.data.user.role").value("USER"));
        }

        @Test
        @DisplayName("错误密码登录返回 401")
        void should_return_401_when_password_is_wrong() throws Exception {
            String loginJson = "{\"username\":\"admin\",\"password\":\"wrongpassword\"}";

            mockMvc.perform(post("/api/auth/login")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(loginJson))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.code").value(401))
                    .andExpect(jsonPath("$.message").value("用户名或密码错误"));
        }

        @Test
        @DisplayName("被停用用户登录返回 403")
        void should_return_403_when_user_is_disabled() throws Exception {
            String createJson = "{\"username\":\"disabled_user\",\"password\":\"123456\",\"role\":\"USER\"}";
            String token = loginAndGetToken("admin", "123456");

            MvcResult createResult = mockMvc.perform(post("/api/admin/users")
                            .header("satoken", token)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(createJson))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.code").value(200))
                    .andReturn();

            Map<String, Object> response = objectMapper.readValue(
                    createResult.getResponse().getContentAsString(), Map.class);
            Map<String, Object> data = (Map<String, Object>) response.get("data");
            int userId = ((Number) data.get("id")).intValue();

            mockMvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders
                            .patch("/api/admin/users/" + userId + "/enabled")
                            .header("satoken", token)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"enabled\":false}"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.code").value(200));

            String loginJson = "{\"username\":\"disabled_user\",\"password\":\"123456\"}";

            mockMvc.perform(post("/api/auth/login")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(loginJson))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.code").value(403))
                    .andExpect(jsonPath("$.message").value("账号已被禁用"));
        }

        @Test
        @DisplayName("不存在的用户名登录返回 401")
        void should_return_401_when_user_not_exists() throws Exception {
            String loginJson = "{\"username\":\"nonexistent\",\"password\":\"123456\"}";

            mockMvc.perform(post("/api/auth/login")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(loginJson))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.code").value(401))
                    .andExpect(jsonPath("$.message").value("用户名或密码错误"));
        }
    }

    @Nested
    @DisplayName("退出")
    class Logout {

        @Test
        @DisplayName("已登录用户退出成功")
        void should_logout_successfully_when_logged_in() throws Exception {
            String token = loginAndGetToken("admin", "123456");

            mockMvc.perform(post("/api/auth/logout")
                            .header("satoken", token))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.code").value(200));
        }

        @Test
        @DisplayName("未登录调用退出返回 401")
        void should_return_401_when_not_logged_in() throws Exception {
            mockMvc.perform(post("/api/auth/logout"))
                    .andExpect(status().isUnauthorized())
                    .andExpect(jsonPath("$.code").value(401));
        }
    }

    @Nested
    @DisplayName("权限")
    class Authorization {

        @Test
        @DisplayName("user1 访问管理接口返回 403")
        void should_return_403_when_user_accesses_admin_api() throws Exception {
            String token = loginAndGetToken("user1", "123456");

            mockMvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders
                            .get("/api/admin/products")
                            .header("satoken", token))
                    .andExpect(status().isForbidden())
                    .andExpect(jsonPath("$.code").value(403))
                    .andExpect(jsonPath("$.message").value("无权限访问管理员接口"));
        }

        @Test
        @DisplayName("admin 访问管理接口正常")
        void should_allow_admin_to_access_admin_api() throws Exception {
            String token = loginAndGetToken("admin", "123456");

            mockMvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders
                            .get("/api/admin/products")
                            .header("satoken", token))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.code").value(200));
        }

        @Test
        @DisplayName("未登录访问需认证接口返回 401")
        void should_return_401_when_unauthenticated() throws Exception {
            mockMvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders
                            .get("/api/orders"))
                    .andExpect(status().isUnauthorized())
                    .andExpect(jsonPath("$.code").value(401));
        }
    }
}

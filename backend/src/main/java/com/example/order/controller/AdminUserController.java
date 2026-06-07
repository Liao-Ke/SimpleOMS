package com.example.order.controller;

import cn.dev33.satoken.annotation.SaCheckRole;
import com.example.order.common.Result;
import com.example.order.dto.*;
import com.example.order.service.AdminUserService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/admin/users")
@RequiredArgsConstructor
@SaCheckRole("ADMIN")
public class AdminUserController {

    private final AdminUserService adminUserService;

    @GetMapping
    public Result<PageResult<UserVO>> listUsers(
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(required = false) String username,
            @RequestParam(required = false) String role,
            @RequestParam(required = false) Boolean enabled) {
        return adminUserService.listUsers(page, size, username, role, enabled);
    }

    @PostMapping
    public Result<UserVO> createUser(@Valid @RequestBody UserCreateRequest request) {
        return adminUserService.createUser(request);
    }

    @PatchMapping("/{id}/enabled")
    public Result<?> updateEnabled(@PathVariable Long id, @Valid @RequestBody UpdateEnabledRequest request) {
        return adminUserService.updateEnabled(id, request);
    }

    @PatchMapping("/{id}/password")
    public Result<?> resetPassword(@PathVariable Long id, @Valid @RequestBody ResetPasswordRequest request) {
        return adminUserService.resetPassword(id, request);
    }

    @PatchMapping("/{id}/role")
    public Result<?> updateRole(@PathVariable Long id, @Valid @RequestBody UpdateRoleRequest request) {
        return adminUserService.updateRole(id, request);
    }
}

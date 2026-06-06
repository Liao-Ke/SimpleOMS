package com.example.order.controller;

import cn.dev33.satoken.annotation.SaCheckLogin;
import com.example.order.common.Result;
import com.example.order.dto.LoginRequest;
import com.example.order.service.AuthService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;

    @PostMapping("/login")
    public Result<?> login(@Valid @RequestBody LoginRequest request) {
        return authService.login(request);
    }

    @SaCheckLogin
    @PostMapping("/logout")
    public Result<?> logout() {
        return authService.logout();
    }
}

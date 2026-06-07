package com.example.order.service.impl;

import cn.dev33.satoken.stp.StpUtil;
import com.example.order.common.BusinessException;
import com.example.order.common.Result;
import com.example.order.dto.LoginRequest;
import com.example.order.entity.User;
import com.example.order.repository.UserRepository;
import com.example.order.service.AuthService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;

import java.util.Map;

@Service
@RequiredArgsConstructor
public class AuthServiceImpl implements AuthService {

    private final UserRepository userRepository;

    @Override
    public Result<?> login(LoginRequest request) {
        User user = userRepository.findByUsername(request.getUsername())
                .orElseThrow(() -> new BusinessException(401, "用户名或密码错误"));

        if (!user.getEnabled()) {
            throw new BusinessException(403, "账号已被禁用");
        }

        BCryptPasswordEncoder encoder = new BCryptPasswordEncoder();
        if (!encoder.matches(request.getPassword(), user.getPassword())) {
            throw new BusinessException(401, "用户名或密码错误");
        }

        StpUtil.login(user.getId());
        String tokenValue = StpUtil.getTokenInfo().getTokenValue();

        return Result.ok("登录成功", Map.of(
                "token", tokenValue,
                "user", Map.of(
                        "id", user.getId(),
                        "username", user.getUsername(),
                        "role", user.getRole().name()
                )
        ));
    }

    @Override
    public Result<?> logout() {
        StpUtil.logout();
        return Result.ok("退出成功", null);
    }
}

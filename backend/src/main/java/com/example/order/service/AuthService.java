package com.example.order.service;

import com.example.order.common.Result;
import com.example.order.dto.LoginRequest;

public interface AuthService {

    Result<?> login(LoginRequest request);

    Result<?> logout();
}

package com.example.order.service;

import com.example.order.common.Result;
import com.example.order.dto.*;

public interface AdminUserService {

    Result<PageResult<UserVO>> listUsers(int page, int size, String username, String role, Boolean enabled);

    Result<UserVO> createUser(UserCreateRequest dto);

    Result<?> updateEnabled(Long id, UpdateEnabledRequest dto);

    Result<?> resetPassword(Long id, ResetPasswordRequest dto);

    Result<?> updateRole(Long id, UpdateRoleRequest dto);
}

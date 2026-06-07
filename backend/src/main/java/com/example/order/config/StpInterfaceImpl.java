package com.example.order.config;

import cn.dev33.satoken.stp.StpInterface;
import com.example.order.entity.User;
import com.example.order.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

@Component
@RequiredArgsConstructor
public class StpInterfaceImpl implements StpInterface {

    private final UserRepository userRepository;

    @Override
    public List<String> getPermissionList(Object loginId, String loginType) {
        return new ArrayList<>();
    }

    @Override
    public List<String> getRoleList(Object loginId, String loginType) {
        Long userId = Long.valueOf(loginId.toString());
        return userRepository.findById(userId)
                .map(user -> List.of(user.getRole().name()))
                .orElseGet(ArrayList::new);
    }
}

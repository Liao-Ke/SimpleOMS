package com.example.order.service.impl;

import cn.dev33.satoken.stp.StpUtil;
import com.example.order.common.BusinessException;
import com.example.order.common.Result;
import com.example.order.common.UserRoleEnum;
import com.example.order.dto.*;
import com.example.order.entity.User;
import com.example.order.repository.UserRepository;
import com.example.order.service.AdminUserService;
import jakarta.persistence.criteria.Predicate;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class AdminUserServiceImpl implements AdminUserService {

    private final UserRepository userRepository;

    private UserVO toVO(User user) {
        UserVO vo = new UserVO();
        vo.setId(user.getId());
        vo.setUsername(user.getUsername());
        vo.setRole(user.getRole().name());
        vo.setEnabled(user.getEnabled());
        vo.setCreateTime(user.getCreateTime());
        vo.setUpdateTime(user.getUpdateTime());
        return vo;
    }

    @Override
    public Result<PageResult<UserVO>> listUsers(int page, int size, String username, String role, Boolean enabled) {
        int safePage = page <= 0 ? 1 : page;
        int safeSize = size <= 0 ? 10 : size;
        UserRoleEnum roleFilter = null;
        if (role != null && !role.isBlank()) {
            try {
                roleFilter = UserRoleEnum.valueOf(role.trim().toUpperCase(Locale.ROOT));
            } catch (IllegalArgumentException e) {
                throw new BusinessException(400, "无效的用户角色");
            }
        }

        UserRoleEnum finalRoleFilter = roleFilter;
        Specification<User> spec = (root, cq, cb) -> {
            List<Predicate> predicates = new ArrayList<>();

            if (username != null && !username.isBlank()) {
                predicates.add(cb.like(root.get("username"), "%" + username + "%"));
            }
            if (finalRoleFilter != null) {
                predicates.add(cb.equal(root.get("role"), finalRoleFilter));
            }
            if (enabled != null) {
                predicates.add(cb.equal(root.get("enabled"), enabled));
            }

            return cb.and(predicates.toArray(new Predicate[0]));
        };

        PageRequest pageable = PageRequest.of(safePage - 1, safeSize, Sort.by(Sort.Direction.DESC, "createTime"));
        Page<User> result = userRepository.findAll(spec, pageable);
        List<UserVO> voList = result.getContent().stream()
                .map(this::toVO)
                .collect(Collectors.toList());

        return Result.ok(PageResult.of(new PageImpl<>(voList, pageable, result.getTotalElements())));
    }

    @Override
    public Result<UserVO> createUser(UserCreateRequest dto) {
        if (userRepository.existsByUsername(dto.getUsername())) {
            throw new BusinessException(409, "用户名已存在");
        }

        BCryptPasswordEncoder encoder = new BCryptPasswordEncoder();
        User user = new User();
        user.setUsername(dto.getUsername());
        user.setPassword(encoder.encode(dto.getPassword()));
        user.setRole(dto.getRole() != null ? dto.getRole() : UserRoleEnum.USER);
        user.setEnabled(dto.getEnabled() != null ? dto.getEnabled() : true);

        userRepository.save(user);
        return Result.ok("用户创建成功", toVO(user));
    }

    @Override
    public Result<?> updateEnabled(Long id, UpdateEnabledRequest dto) {
        Long currentUserId = StpUtil.getLoginIdAsLong();
        if (id.equals(currentUserId)) {
            throw new BusinessException(403, "不能停用自身账号");
        }

        User user = userRepository.findById(id)
                .orElseThrow(() -> new BusinessException(404, "用户不存在"));

        user.setEnabled(dto.getEnabled());
        userRepository.save(user);

        return Result.ok(dto.getEnabled() ? "账号已启用" : "账号已停用", null);
    }

    @Override
    public Result<?> resetPassword(Long id, ResetPasswordRequest dto) {
        User user = userRepository.findById(id)
                .orElseThrow(() -> new BusinessException(404, "用户不存在"));

        BCryptPasswordEncoder encoder = new BCryptPasswordEncoder();
        user.setPassword(encoder.encode(dto.getNewPassword()));
        userRepository.save(user);

        return Result.ok("密码已重置", null);
    }

    @Override
    public Result<?> updateRole(Long id, UpdateRoleRequest dto) {
        Long currentUserId = StpUtil.getLoginIdAsLong();
        if (id.equals(currentUserId)) {
            throw new BusinessException(403, "不能修改自身角色");
        }

        User user = userRepository.findById(id)
                .orElseThrow(() -> new BusinessException(404, "用户不存在"));

        user.setRole(dto.getRole());
        userRepository.save(user);

        return Result.ok("角色已更新", null);
    }
}

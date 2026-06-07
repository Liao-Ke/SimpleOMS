# 管理员功能后端服务实现

## 目标
在数据库变更完成后，实现管理员功能的后端服务和 API。

## 修改范围

### 认证与授权层
| 文件 | 变更 |
|------|------|
| `config/StpInterfaceImpl.java` | 注入 UserRepository，`getRoleList()` 从数据库读取角色 |
| `service/impl/AuthServiceImpl.java` | `login()` 增加 `enabled` 检查；响应增加 `role` 字段 |
| `common/GlobalExceptionHandler.java` | 新增 `NotRoleException` 与请求体格式错误处理 |

### DTO 层
| 文件 | 说明 |
|------|------|
| `dto/ProductCreateRequest.java` | name、price、description、stock 的必填/长度/非负校验 |
| `dto/ProductUpdateRequest.java` | 全部可选字段；提供长度/非负校验 |
| `dto/ProductVO.java` | id, name, price, description, stock, createTime, updateTime |
| `dto/UserCreateRequest.java` | username、password 的必填与长度校验；role(UserRoleEnum)、enabled 可选 |
| `dto/UserVO.java` | id, username, role, enabled, createTime, updateTime |
| `dto/UpdateEnabledRequest.java` | enabled(@NotNull) |
| `dto/ResetPasswordRequest.java` | newPassword 必填与长度校验 |
| `dto/UpdateRoleRequest.java` | role(@NotNull) |
| `dto/OrderQueryRequest.java` | 新增 userId(Long), username(String) 字段 |

### 仓库层
| 文件 | 变更 |
|------|------|
| `repository/ProductRepository.java` | 扩展 `JpaSpecificationExecutor` |
| `repository/UserRepository.java` | 扩展 `JpaSpecificationExecutor`；新增 `existsByUsername()` |

### 服务层
| 文件 | 说明 |
|------|------|
| `service/AdminProductService.java` | 产品 CRUD 接口 |
| `service/impl/AdminProductServiceImpl.java` | 分页+关键词搜索；删除前检查订单引用 |
| `service/AdminUserService.java` | 用户管理接口 |
| `service/impl/AdminUserServiceImpl.java` | 分页+多条件筛选；自保护校验；BCrypt 加密 |
| `service/impl/OrderServiceImpl.java` | 管理员跳过归属校验；支持 userId/username 筛选 |

### 控制器层
| 文件 | 说明 |
|------|------|
| `controller/AdminProductController.java` | `/api/admin/products`，`@SaCheckRole("ADMIN")` |
| `controller/AdminUserController.java` | `/api/admin/users`，`@SaCheckRole("ADMIN")` |

## 验证方式

通过 60 项后端集成测试和前端构建验证：
1. admin 登录返回 role: "ADMIN"
2. admin 查看产品列表 ✓
3. admin 查看用户列表 ✓
4. admin 查看所有用户订单 ✓
5. user1 无法访问 /api/admin/products → 403
6. user1 无法访问 /api/admin/users → 403
7. admin 创建用户 ✓
8. 被停用用户无法登录 → 403
9. admin 创建产品 ✓
10. admin 更新产品 ✓
11. admin 查看 user1 的订单 ✓
12. admin 修改 user1 订单状态 ✓
13. admin 不能停用自身 → 403
14. admin 不能修改自身角色 → 403
15. admin 重置用户密码 ✓
16. 删除未被引用产品 ✓
17. 删除被引用产品 → 409
18. user1 不能查看 admin 的订单 → 403
19. admin 按 userId 筛选订单 ✓
20. admin 按 username 筛选订单 ✓
21. 管理端页面类型检查与生产构建 ✓
22. test profile 使用内存 Sa-Token DAO，测试不依赖 Redis/socket ✓

## 已知限制
- 不强制踢出被停用用户的 token（最多 24h 过期）
- 无操作审计日志
- 无批量操作

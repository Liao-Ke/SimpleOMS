# 管理员功能 V1.2 — 架构设计文档

## 1. 业务本质与范围

**核心能力**：在现有单用户租户模型上叠加"管理员全站视角"的能力层，不改变现有数据模型根基，仅通过角色鉴权区分 ADMIN 与 USER 的访问边界。

**范围**：
- 产品管理（CRUD）
- 用户管理（新增、启用/停用、重置密码、角色调整）
- 订单全站视角（管理员可查看/操作所有用户订单）
- 安全防护（自保护规则）

**本期不包含**：操作审计日志、停用用户时踢出已登录 token、报表、批量操作、用户自助注册。

## 2. 架构全景图

```
┌─────────────────────────────────────────────────────┐
│                    Controller 层                      │
│  ┌──────────┐  ┌─────────────────┐  ┌────────────┐  │
│  │OrderCtrl │  │AdminProductCtrl │  │AdminUserCtrl│  │
│  │@SaCheck  │  │@SaCheckRole     │  │@SaCheckRole │  │
│  │Login     │  │("ADMIN")        │  │("ADMIN")    │  │
│  └────┬─────┘  └───────┬─────────┘  └──────┬─────┘  │
├───────┼─────────────────┼──────────────────┼─────────┤
│       │          Service 层                  │         │
│  ┌────┴──────┐  ┌───────┴─────────┐  ┌─────┴──────┐ │
│  │OrderSvc   │  │AdminProductSvc │  │AdminUserSvc│ │
│  │(角色感知) │  │                 │  │(自保护校验)│ │
│  └────┬──────┘  └───────┬─────────┘  └─────┬──────┘ │
├───────┼─────────────────┼──────────────────┼─────────┤
│       │          Repository / 数据层                 │
│  ┌────┴───┐  ┌──────┴──────┐  ┌─────────┴──────┐   │
│  │ Order  │  │   Product   │  │   User         │   │
│  │ Repo   │  │   Repo      │  │   Repo         │   │
│  └────────┘  └─────────────┘  └────────────────┘   │
└─────────────────────────────────────────────────────┘

认证流程：登录 → StpUtil.login(id) → StpInterfaceImpl 从 DB 读角色
                          ↓
            AuthServiceImpl 校验 enabled 状态
                          ↓
            返回 token + user(id, username, role)

鉴权流程：SaInterceptor → @SaCheckRole("ADMIN") → StpInterfaceImpl.getRoleList()
```

### 关键数据流

**管理员查看所有订单**：
```
GET /api/orders
  → OrderController.listOrders()
    → OrderServiceImpl.listOrders()
      → if StpUtil.hasRole("ADMIN") → 跳过 userId 过滤，可选 userId/username 筛选
      → else → 按当前用户 ID 过滤
```

**管理员操作他人订单**：
```
DELETE/PATCH /api/orders/{id}
  → OrderServiceImpl.deleteOrder/changeStatus()
    → if StpUtil.hasRole("ADMIN") → 跳过归属 403 检查（保留状态流转校验）
```

**管理员自保护**：
```
PATCH /api/admin/users/{id}/enabled   → if targetId == currentUserId → 403
PATCH /api/admin/users/{id}/role      → if targetId == currentUserId && newRole != ADMIN → 403
```

## 3. ADR 关键决策记录

### ADR-001：角色存储方式

- **背景**：需要区分 ADMIN 和 USER 两种角色
- **选项**：
  - A) 数据库字符串字段 `role VARCHAR(20)`，`@Enumerated(STRING)`
  - B) 数据库整数字段 + `@Enumerated(ORDINAL)`
  - C) 独立 `user_role` 关联表
- **决策**：选 A（字符串枚举）
- **后果**：
  - 可读性好，直接查看数据库即可理解角色
  - 无插入顺序问题（ORDINAL 的已知陷阱）
  - 比关联表简单，当前只有两种角色，无需复杂 RBAC
  - 索引效率略低于整数，但用户量不大，性能差异可忽略

### ADR-002：管理员权限实现方式

- **背景**：管理员需要绕过订单归属校验
- **选项**：
  - A) 在每个方法内用 `if (isAdmin) skip check` 判断
  - B) 抽取独立的 `AdminOrderService`，继承或组合 `OrderServiceImpl`
  - C) AOP 切面，按角色自动切换数据过滤规则
- **决策**：选 A（方法内角色判断）
- **后果**：
  - 最简单、最直观，代码改动集中在一处
  - 避免引入继承/切面的复杂性
  - 每个方法约增加 3-5 行判断代码，可接受
  - 若未来权限规则复杂化（如多管理员层级），需重构

### ADR-003：管理员不能代替用户创建订单

- **背景**：PRD 明确规定管理员不能代替用户创建订单，订单仍归属于登录用户
- **决策**：`createOrder()` 和 `updateOrder()` 不做任何管理员特殊处理
- **后果**：
  - 最小修改范围，零风险
  - 管理员若需帮用户下单，需使用该用户账号登录（设计意图）

### ADR-004：停用用户不强制踢出

- **背景**：PRD 标注"第一版不需要"强制踢出已登录被停用用户
- **决策**：仅做登录时校验 enabled 字段，不主动失效已有 token
- **后果**：
  - 实现简单，无 Redis token 扫描开销
  - 已登录的被停用用户在 token 过期前仍可操作（最多 24 小时）
  - 下次登录时会被拦截
  - 后续版本可通过 Sa-Token 的 `StpUtil.kickout()` 补全

### ADR-005：产品删除被引用时拒绝

- **背景**：产品可能被订单引用
- **决策**：删除前检查 `orderRepository.existsByProductId(productId)`，若存在则返回 409
- **后果**：
  - 简单可靠，无级联删除风险
  - 需在 OrderRepository 新增 `existsByProductId` 方法
  - 不使用软删除（deleted 标记），因为当前无此字段且会增加查询复杂度

## 4. 数据模型变更

### User 实体新增字段

| 字段 | 类型 | 默认值 | 注解 |
|------|------|--------|------|
| `role` | `@Enumerated(STRING)` | `UserRoleEnum.USER` | `@Column(length=20, nullable=false)` |
| `enabled` | `Boolean` | `true` | `@Column(nullable=false)` |
| `updateTime` | `LocalDateTime` | — | `@UpdateTimestamp` |

### UserRoleEnum

```java
public enum UserRoleEnum {
    ADMIN("管理员"),
    USER("普通用户");
}
```

### Product 实体新增字段

| 字段 | 类型 | 注解 |
|------|------|------|
| `updateTime` | `LocalDateTime` | `@UpdateTimestamp` |

### 新增索引

- `sys_user`：`INDEX idx_role_enabled (role, enabled)`

### 种子数据更新

| 用户 | role | enabled |
|------|------|---------|
| admin | ADMIN | true |
| user1 | USER | true |

## 5. 接口契约

### 5.1 产品管理 `/api/admin/products`

| 方法 | 路径 | 请求体 | 响应 | 说明 |
|------|------|--------|------|------|
| GET | `/api/admin/products` | Query: page, size, keyword | `PageResult<ProductVO>` | 分页+关键词搜索 |
| GET | `/api/admin/products/{id}` | — | `ProductVO` | 详情 |
| POST | `/api/admin/products` | `{name, price, description, stock}` | `ProductVO` | 新增 |
| PUT | `/api/admin/products/{id}` | `{name?, price?, description?, stock?}` | `ProductVO` | 更新 |
| DELETE | `/api/admin/products/{id}` | — | — | 被引用返回 409 |

### 5.2 用户管理 `/api/admin/users`

| 方法 | 路径 | 请求体 | 响应 | 说明 |
|------|------|--------|------|------|
| GET | `/api/admin/users` | Query: page, size, username?, role?, enabled? | `PageResult<UserVO>` | 分页+筛选 |
| POST | `/api/admin/users` | `{username, password, role?, enabled?}` | `UserVO` | 新增（用户名重复 409，默认启用） |
| PATCH | `/api/admin/users/{id}/enabled` | `{enabled: boolean}` | — | 不能停用自身 |
| PATCH | `/api/admin/users/{id}/password` | `{newPassword}` | — | BCrypt 加密后存储 |
| PATCH | `/api/admin/users/{id}/role` | `{role}` | — | 不能降级自身 |

### 5.3 订单查询扩展（现有 `/api/orders`）

`OrderQueryRequest` 新增字段（仅管理员可用）：
- `userId` (Long) — 按用户 ID 筛选
- `username` (String) — 按用户名筛选

### 5.4 登录响应扩展

现有 `POST /api/auth/login` 响应增加 `role` 字段：
```json
{
  "code": 200,
  "data": {
    "token": "...",
    "user": {
      "id": 1,
      "username": "admin",
      "role": "ADMIN"
    }
  }
}
```

### 5.5 统一错误码

| 场景 | code | message |
|------|------|---------|
| 非管理员访问管理接口 | 403 | "无权限访问管理员接口" |
| 账号已被停用（登录时） | 403 | "账号已被禁用" |
| 停用自身 | 403 | "不能停用自身账号" |
| 降级自身角色 | 403 | "不能修改自身角色" |
| 产品被订单引用（删除时） | 409 | "该产品已被订单引用，无法删除" |
| 用户名已存在（新增用户时） | 409 | "用户名已存在" |
| 用户不存在 | 404 | "用户不存在" |

## 6. 安全与风险分析

### 安全措施
- `@SaCheckRole("ADMIN")` 覆盖所有 `/api/admin/**` 端点
- `GlobalExceptionHandler` 统一处理 `NotRoleException` → 403
- 自保护：管理员不能停用/降级自身
- 产品删除前校验引用关系
- 用户新增：BCrypt 加密密码，用户名唯一性校验
- 被停用用户登录时返回 403

### 风险与缓解
| 风险 | 等级 | 缓解 |
|------|------|------|
| 被停用用户 token 未失效 | 低 | 24h 后自然过期；V1.3 补 kickout |
| 管理员误删用户 | 低 | 当前无用户删除 API，仅停用 |
| 并发产品删除与下单 | 极低 | 当前规模不考虑悲观锁 |

### 性能考量
- `idx_role_enabled` 覆盖用户列表常用筛选组合
- 管理员查全站订单时排序/分页无额外开销（仅去掉 WHERE userId= 子句）
- 无 N+1 查询风险（现有 JPA 无级联 Fetch）

## 7. 实施顺序（依赖关系）

```
阶段1: 数据库变更
  ├── UserRoleEnum 枚举
  ├── User 实体新增 role/enabled/updateTime
  ├── Product 实体新增 updateTime
  ├── OrderRepository 新增 existsByProductId 方法
  └── DataInitializer 种子数据

阶段2: 后端服务
  ├── StpInterfaceImpl 从 DB 读取角色
  ├── AuthServiceImpl: 登录返回 role + 校验 enabled
  ├── GlobalExceptionHandler: 处理 NotRoleException
  ├── AdminProductController + AdminProductService
  ├── AdminUserController + AdminUserService
  └── OrderServiceImpl: 管理员跳过归属校验
       └── OrderQueryRequest 新增 userId/username

阶段3: 测试
  └── 管理员功能集成测试
```

## 8. 已知限制
- 不强制踢出被停用用户的 token
- 无操作审计日志
- 无批量操作
- User 无软删除字段（当前无用户删除需求）
- 仅支持单级角色（ADMIN/USER），无细粒度权限

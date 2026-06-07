# SimpleOMS 架构说明

## 目标

SimpleOMS 是前后端分离的轻量级订单管理系统。当前稳定范围包含登录/退出、普通用户订单管理，以及 ADMIN 管理员的产品管理、用户管理和全站订单处理。

## 模块职责

- `backend/`：Spring Boot API 服务，负责认证授权、业务校验、数据隔离和持久化。
- `frontend/`：Vue 3 + Vite 管理界面，负责登录态保存、路由守卫、订单工作台和管理员页面。
- `docs/`：稳定架构、设计、运维与测试说明。
- `features/`：每次功能实现、修复和优化的交付说明。

## 认证与权限

- 登录接口返回 Sa-Token token 和用户信息：`id`、`username`、`role`。
- `StpInterfaceImpl` 从数据库读取当前用户角色。
- 普通用户只能访问自己的订单。
- ADMIN 可访问 `/api/admin/products`、`/api/admin/users`，并在 `/api/orders` 获得全站订单视角。
- 被禁用用户不能登录；当前版本不主动踢出已登录 token。

## 管理员功能

### 产品管理

- 后端接口：`/api/admin/products`
- 能力：分页查询、关键词搜索、新增、编辑、删除。
- `stock` 表示当前可用库存。订单创建会占用库存，取消或删除待处理订单会释放库存，完成订单保持库存扣减结果。
- 删除前检查订单引用；已被订单引用的产品返回 409。

### 用户管理

- 后端接口：`/api/admin/users`
- 能力：分页与条件查询、新增用户、启用/禁用、重置密码、调整角色。
- 自保护规则：管理员不能禁用自身，也不能修改自身角色。

### 全站订单

- 后端复用 `/api/orders`，由 `OrderServiceImpl` 根据当前角色决定数据范围。
- ADMIN 不按当前用户 ID 限制订单列表，可额外按 `userId`、`username`、产品、状态和时间筛选。
- ADMIN 可完成/取消任意待处理订单，可删除任意待处理或已取消订单。
- 订单写操作在事务内联动库存：创建按数量扣减，修改待处理订单按数量差额调整，取消或删除待处理订单回补，完成订单不回补。
- 订单写操作通过订单行与产品行悲观写锁串行化，避免并发修改同一订单时重复调整库存，也避免并发创建或修改订单时读取到相同产品库存导致超卖。

## 前端数据流

- `frontend/src/stores/auth.ts` 保存 token 和用户信息。
- `frontend/src/router/index.ts` 通过 `requiresAuth` 与 `requiresAdmin` 做路由守卫。
- `frontend/src/api/client.ts` 自动携带 token，收到 401 后清空本地登录态并跳转登录页。
- 管理员页面位于 `frontend/src/views/admin/`，通过 TDesign 组件提供表格、筛选、弹窗、加载、空状态和错误状态。

## 测试策略

- 后端集成测试使用 H2 内存数据库。
- test profile 使用内存 Sa-Token DAO，避免测试依赖 Redis。
- `BaseIntegrationTest` 使用 `WebEnvironment.MOCK` 和 `MockMvc`，不启动真实端口。
- 前端通过 `pnpm run build` 执行类型检查和生产构建。

## 已知限制

- 无管理员操作审计日志。
- 无批量产品、用户或订单操作。
- 禁用用户不会立即踢出已有 token。
- 订单表没有库存占用标记；已有历史订单启用库存联动前需要人工对账。

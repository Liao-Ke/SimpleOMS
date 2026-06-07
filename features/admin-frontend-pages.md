# 前端管理员功能页面实现

## 目标
实现管理员三大功能页面：产品管理 CRUD、用户管理、全站订单管理。

## 修改范围
- `frontend/src/views/admin/ProductListView.vue` — 产品管理页面（从占位页重写）
- `frontend/src/views/admin/UserListView.vue` — 用户管理页面（从占位页重写）
- `frontend/src/views/admin/AdminOrderListView.vue` — 全站订单管理页面（从占位页重写）

## 核心实现

### 1. 产品管理页面
- 产品列表表格：ID、名称、单价、库存、描述、创建时间
- 服务端分页与关键词搜索，调用 `/api/admin/products`
- 新增/编辑产品 Dialog：名称(必填)、单价(>=0)、库存(>=0整数)、描述(最长500)
- 删除产品确认弹窗，409 冲突提示（已被订单引用）
- 加载骨架屏、错误状态（含重试）、空状态（含新增引导）
- 搜索：按产品名称关键词过滤
- 响应式：桌面表格视图 + 移动端卡片视图（720px 断点）

### 2. 用户管理页面
- 用户列表表格：ID、用户名、角色(内联下拉切换)、启用状态(Switch开关)、创建时间
- 服务端分页（API 支持 page/size/username/role/enabled 参数）
- 新增用户 Dialog：用户名(唯一)、密码(>=6位)、角色
- 角色切换：调用 `PATCH /api/admin/users/{id}/role`，禁止降级当前登录管理员
- 启用/禁用：调用 `PATCH /api/admin/users/{id}/enabled`，禁止禁用当前登录管理员
- 重置密码：确认弹窗 + 新密码输入
- 搜索、加载态、空态、错误态完整处理
- 响应式布局

### 3. 全站订单管理页面
- 复用 OrderListView 核心模式，调用角色感知的 `/api/orders`
- 表格新增"所属用户"列
- 管理员可对任意待处理订单执行完成/取消操作
- 管理员可删除任意待处理/已取消订单
- 订单详情抽屉（复用 OrderDetailDrawer 组件）
- 确认弹窗含订单摘要信息
- 筛选：用户名、用户 ID、产品名称、状态、下单时间范围
- 响应式：桌面表格 + 移动端卡片

### 通用特性
- 使用 TDesign 组件（Table, Dialog, Form, Select, Switch, Pagination 等）
- 一致的页面内动画（page-in keyframe）
- 统一的 toolbar/workspace/filter-bar 布局模式
- 刷新时间戳显示
- 键盘可操作（表单提交、回车搜索）
- 所有操作有确认弹窗，错误有 MessagePlugin 提示

## 影响范围
- admin 目录下三个视图文件
- `frontend/src/api/products.ts`、`frontend/src/api/users.ts`、`frontend/src/api/orders.ts` 管理端 API 封装
- `frontend/src/api/types.ts` 类型定义
- 复用现有组件（OrderDetailDrawer、StatusTag）
- 复用现有工具函数（formatMoney、formatDateTime、formatDateRangeValue）
- 无新增依赖，无 API 变更

## 验证方式
- `pnpm run build` 类型检查通过，构建成功
- 后端 `mvn test` 60 个集成测试通过

## 已知限制
- 无批量产品/用户/订单操作
- 无管理员操作审计日志

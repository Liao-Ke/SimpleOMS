# AGENTS.md — 订单管理系统 (SimpleOMS)

## 技术栈

| 层级 | 技术 |
|------|------|
| 后端 | Spring Boot + Maven + Spring Data JPA (Hibernate) |
| 认证 | Sa-Token (token 存 Redis，有效期 24h) |
| 数据库 | MySQL 8.0，库名 `order_system`，字符集 utf8mb4 |
| 缓存 | Redis 7.x |
| 前端 | Vue 3 + Vite + pnpm + Vue Router + ofetch |
| UI | TDesign Vue Next |

## 项目结构

```
order-management/
├── backend/          # Spring Boot Maven 工程
├── frontend/         # Vue 3 Vite 工程（pnpm）
└── docs/             # 设计文档、PRD、API 文档等
```

## 常用命令

```bash
# 后端
mvn spring-boot:run                  # 开发启动（backend/ 下）
mvn clean package -DskipTests        # 打包

# 前端
pnpm install                          # 安装依赖（frontend/ 下）
pnpm dev                              # 开发服务器 (localhost:5173)
pnpm build                            # 生产构建
```

## 架构要点

- **前后端分离**，开发时后端 8080，前端 5173
- **统一响应格式**：`{ "code": 200, "message": "...", "data": {} }`
- 状态码：200 成功 / 400 参数错误 / 401 未登录或凭证错误 / 403 无权限 / 404 不存在 / 409 状态冲突
- **数据隔离**：订单查询自动按当前登录用户 ID 过滤；修改、删除、状态变更前校验归属
- **订单状态流转**：待处理(0) → 已完成(1)/已取消(2)，终态不可再变更
- **金额**：后端计算 `unitPrice × quantity`，订单冗余单价快照
- 前端 ofetch 封装：自动携带 token；收到 401 清空本地 token 并跳转登录页
- 数据库 `ddl-auto`：开发用 `update`，生产必须改为 `validate` 或 `none`

## Git 约定

- 分支模型：简化 Git Flow（`main` / `develop` / `feature/*` / `bugfix/*`）
- 提交：Conventional Commits，**subject 用中文**，如 `feat(backend): 实现用户登录认证接口`
- 合并用 `--no-ff`，禁止直接向 `main`/`develop` 提交

## 本期范围

- 三张表：`sys_user` / `product` / `order`
- 功能：登录/退出、订单 CRUD、状态变更
- **不包含**：产品管理、用户管理、注册、支付、库存扣减、报表、批量导入导出

## MCP 工具

已配置 `chrome-devtools` 和 `tdesign-mcp-server`（TDesign 组件文档查询）。

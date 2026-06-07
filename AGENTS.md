# AGENTS.md — 订单管理系统 (SimpleOMS)

## 启动顺序

1. `podman-compose up -d`（或 `docker compose up -d`）：启动 MySQL + Redis
2. `mvn spring-boot:run -Dspring-boot.run.profiles=dev`：后端（backend/ 下，8080 端口）
3. 前端待创建，暂无启动命令

**无 Maven Wrapper**，使用系统 Maven：`/home/Lsk/Jetbrains/apps/intellij-idea-ultimate/plugins/maven/lib/maven3/bin/`

## 技术栈

| 层级 | 技术 |
|------|------|
| 后端 | Spring Boot 3.4.6 + Java 17 + Maven + Spring Data JPA (Hibernate) |
| 认证 | Sa-Token 1.44.0 (token 存 Redis，有效期 24h) |
| 数据库 | MySQL 8.0，库名 `order_system`，字符集 utf8mb4 |
| 缓存 | Redis 7.x |
| 前端 | Vue 3 + Vite + pnpm + Vue Router + ofetch（**尚未创建**） |
| UI | TDesign Vue Next |

## 项目结构

```
SimpleOMS/
├── backend/          # Spring Boot Maven 工程
├── frontend/         # Vue 3 Vite 工程（pnpm）— 待创建
├── docs/             # 设计文档、PRD、API 文档、测试文档、部署文档
└── docker-compose.yml
```

## 常用命令

```bash
# 基础设施
podman-compose up -d                  # 启动 MySQL + Redis（根目录）

# 后端（backend/ 下执行）
mvn spring-boot:run -Dspring-boot.run.profiles=dev   # 开发启动
mvn spring-boot:run                                    # 默认 profile 启动
mvn clean package -DskipTests                          # 打包

# 前端（frontend/ 下执行）— 待创建
pnpm install                          # 安装依赖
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

## 种子数据

`DataInitializer.java` 启动时自动插入测试数据：

| 用户名 | 密码 | 角色 |
|--------|------|------|
| admin | 123456 | 管理员 |
| user1 | 123456 | 普通用户 |

产品：笔记本电脑 (6999元)、机械键盘 (399元)、无线鼠标 (99元)。库存各 100。

## 测试

当前 **无测试**，`src/test/` 尚未创建。新增功能建议补全测试。

## 文档索引

- `docs/设计文档/订单管理系统需求规格说明书（PRD）.md`
- `docs/设计文档/订单管理系统 API 接口文档.md`
- `docs/设计文档/订单管理系统数据库设计文档.md`
- `docs/设计文档/技术选型.md`
- `docs/运维文档/订单管理系统测试文档.md`
- `docs/运维文档/订单管理系统使用与部署文档.md`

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

## Agent skills

### Issue tracker

本仓库的需求、缺陷和 PRD 统一记录在 GitHub Issues 中。Multica 作为 agent 执行层，在 GitHub issue 完成 triage 后使用。详见 `docs/agents/issue-tracker.md`。

### Triage labels

GitHub label 使用面向 triage 和 Multica 交接的命名，避免把 GitHub label 与 Multica 运行状态混用。详见 `docs/agents/triage-labels.md`。

### Domain docs

本仓库使用 single-context 的领域文档布局。详见 `docs/agents/domain.md`。

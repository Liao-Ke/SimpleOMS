# AGENTS.md — 客户中心订单管理系统 (SimpleOMS)

## 启动顺序

1. `podman-compose up -d`（或 `docker compose up -d`）：启动 MySQL + Redis。
2. `mvn spring-boot:run -Dspring-boot.run.profiles=dev`：启动后端（`backend/` 下，8080 端口）。
3. `pnpm install && pnpm dev`：启动前端（`frontend/` 下，5173 端口）。

**无 Maven Wrapper**，优先使用系统 Maven：`/home/Lsk/Jetbrains/apps/intellij-idea-ultimate/plugins/maven/lib/maven3/bin/`。

## 技术栈

| 层级 | 技术 |
| --- | --- |
| 后端 | Spring Boot 3.4.6 + Java 17 + Maven + Spring Data JPA (Hibernate) |
| 认证 | Sa-Token 1.44.0，token 存 Redis，有效期 24 小时 |
| 数据库 | MySQL 8.0，库名 `order_system`，字符集 utf8mb4 |
| 缓存 | Redis 7.x |
| 前端 | Vue 3 + Vite + pnpm + Vue Router + ofetch + TypeScript |
| UI | TDesign Vue Next |

## 项目结构

```text
SimpleOMS/
├── backend/          # Spring Boot Maven 工程
├── frontend/         # Vue 3 Vite 工程
├── docs/             # 需求、设计、API、数据库、测试、部署和开发文档
├── features/         # 独立功能、修复、优化和文档整合记录
└── docker-compose.yml
```

## 常用命令

```bash
# 基础设施
podman-compose up -d

# 后端（backend/ 下执行）
mvn spring-boot:run -Dspring-boot.run.profiles=dev
mvn test
mvn clean package -DskipTests

# 前端（frontend/ 下执行）
pnpm install
pnpm dev
pnpm build
```

## 当前稳定范围

- 登录/退出、Sa-Token 认证、禁用用户登录拦截。
- `ADMIN` / `USER` 两类角色，管理员接口后端强校验。
- 普通用户只能查看和操作自己创建的订单；管理员可查看和处理全站订单。
- 产品管理：普通用户可查上架可售商品，管理员可维护商品编号、分类、规格、单位、售价、成本价、预警库存、优惠配置和上架/下架/停用状态。
- 用户管理：管理员可新增用户、启用/禁用、重置密码、调整角色。
- 客户与地址管理：客户 CRUD、地址 CRUD、默认地址规则、负责人分配与转移、负责人变更日志；订单创建时可选择客户地址并保存地址快照。
- 订单管理：多商品明细订单 CRUD、详情、分页筛选、状态流转，旧单商品请求保持兼容。
- 价格优惠：订单明细支持 0~1 可变折扣，订单级优惠按可优惠明细分摊，系统自动计算总让利金额和总让利比例。
- 优惠审批：固定 20.00% 让利阈值触发待审批，管理员可审批通过或拒绝；待审批或拒绝订单不可完成。
- 库存管理：已建立 `inventory` 实际/占用/可用三口径与 `inventory_flow` 流水；`product.stock` 继续作为可用库存镜像兼容旧接口，创建订单按明细占用库存，修改订单按商品差额调整占用，取消或删除待处理订单释放占用，完成订单扣减实际库存并释放占用。
- 财务收退款：管理员可登记收款和退款，订单详情与应收列表实时计算已收、已退、净收款、未收金额和支付状态。
- 单价与商品快照：订单明细保存 `unitPrice`、商品编号、名称、规格、单位和成本快照，历史订单不受商品资料修改影响；成本和利润按 `ADMIN` / `USER` 粗粒度脱敏。

## 客户中心目标蓝图

2026-06-08 已整合《客户中心订单管理系统 PRD》。后续目标是在当前轻量订单系统基础上扩展：

- 客户资料变更日志和客户关联汇总。
- 可配置字段级成本和利润权限。
- 独立出库单、部分出库、运输签收和退货入库。
- 库存例外审批、出库例外审批、金额调整审批。
- 多级审批、用户/角色可配置让利权限。
- 财务对账、调整后应收、利润口径。
- 出库、部分出库、运输、签收、业务完成、关闭、退货退款。
- 全链路日志追溯与客户、商品、库存、优惠、业绩、财务和利润报表。

## 架构要点

- **前后端分离**：开发时后端 8080，前端 5173。
- **统一响应格式**：`{ "code": 200, "message": "...", "data": {} }`。
- **状态码**：200 成功 / 400 参数错误 / 401 未登录或凭证错误 / 403 无权限 / 404 不存在 / 409 状态冲突。
- **当前订单状态**：待处理(0) → 已完成(1)/已取消(2)，终态不可再变更。
- **目标订单状态**：待确认、已确认、已取消、业务完成、已关闭，并叠加审批、支付、出库、退货和交付状态。
- **当前库存口径**：`inventory.availableStock = inventory.actualStock - inventory.occupiedStock`，`product.stock` 同步为可用库存；当前待处理订单创建即占用库存，完成订单等价当前轻量流程的出库扣减。
- **金额**：当前由后端按明细 `unitPrice × quantity × discount`（折扣 0~1）计算商品折扣后金额，并支持订单级优惠按可优惠明细分摊，计算总让利金额和让利比例；目标版本需支持调整后应收、净收款、未收金额和利润口径。
- **权限**：前端菜单仅改善体验，所有权限必须由后端校验。
- **数据库 `ddl-auto`**：开发用 `update`，生产必须改为 `validate` 或 `none`。

## 种子数据

`DataInitializer.java` 启动时自动插入测试数据：

| 用户名 | 密码 | 角色 |
| --- | --- | --- |
| admin | 123456 | 管理员 |
| user1 | 123456 | 普通用户 |

产品：商品A - 无线鼠标、商品B - 机械键盘、商品C - 显示器支架，默认包含商品编号、分类、规格、单位、售价、成本价、预警库存、优惠配置、上架状态和对应库存三口径记录。

## 测试

- 后端集成测试位于 `backend/src/test/java/com/example/order/`。
- 当前覆盖认证、订单、管理员订单、产品管理、用户管理、订单库存联动、库存三口径和库存流水。
- 前端可通过 `pnpm build` 验证类型检查与生产构建。

## 文档索引

- `docs/architecture.md`
- `docs/设计文档/订单管理系统需求规格说明书（PRD）.md`
- `docs/设计文档/订单管理系统设计文档.md`
- `docs/设计文档/订单管理系统 API 接口文档.md`
- `docs/设计文档/订单管理系统数据库设计文档.md`
- `docs/设计文档/订单管理系统前端页面设计文档.md`
- `docs/设计文档/订单管理系统前端风格指南.md`
- `docs/设计文档/技术选型.md`
- `docs/运维文档/订单管理系统测试文档.md`
- `docs/运维文档/订单管理系统使用与部署文档.md`
- `docs/开发文档/后端开发计划.md`
- `docs/开发文档/开发进度跟踪.md`

## Git 约定

- 分支模型：简化 Git Flow（`main` / `develop` / `feature/*` / `bugfix/*`）。
- 提交：Conventional Commits，subject 用中文，如 `feat(backend): 实现用户登录认证接口`。
- 合并用 `--no-ff`，禁止直接向 `main`/`develop` 提交。

## MCP 工具

已配置 `chrome-devtools` 和 `tdesign-mcp-server`（TDesign 组件文档查询）。

## Agent skills

### Issue tracker

本仓库的需求、缺陷和 PRD 统一记录在 GitHub Issues 中。Multica 作为 agent 执行层，在 GitHub issue 完成 triage 后使用。详见 `docs/agents/issue-tracker.md`。

### Triage labels

GitHub label 使用面向 triage 和 Multica 交接的命名，避免把 GitHub label 与 Multica 运行状态混用。详见 `docs/agents/triage-labels.md`。

### Domain docs

本仓库使用 single-context 的领域文档布局。详见 `docs/agents/domain.md`。

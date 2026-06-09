# SimpleOMS — 客户中心订单管理系统

SimpleOMS 是基于 Spring Boot + Vue 3 的前后端分离订单管理系统。当前代码已支持轻量订单管理闭环：登录/退出、产品列表、订单 CRUD、状态流转、用户数据隔离、管理员产品管理、用户管理和全站订单处理。

2026-06-08 起，产品目标已整合为“客户中心订单管理系统”：后续将围绕客户、地址、商品、库存、订单、审批、收退款、出库、交付、退货退款、日志追溯和报表形成完整业务闭环。当前 README 中“已实现”和“目标规划”分开描述，避免把规划能力误认为已上线。

## 技术栈

| 层级   | 技术                                                  |
| ------ | ----------------------------------------------------- |
| 后端   | Spring Boot 3.4.6 + Java 17 + Spring Data JPA + Maven |
| 认证   | Sa-Token 1.44.0，token 存 Redis，有效期 24 小时       |
| 数据库 | MySQL 8.0，库名 `order_system`                        |
| 缓存   | Redis 7.x                                             |
| 前端   | Vue 3 + Vite + TypeScript + Vue Router + ofetch       |
| UI     | TDesign Vue Next                                      |

## 快速开始

### 1. 启动基础设施

```bash
docker compose up -d
# 或
podman-compose up -d
```

### 2. 启动后端

```bash
cd backend
mvn spring-boot:run -Dspring-boot.run.profiles=dev
```

后端运行于 `http://localhost:8080`。

### 3. 启动前端

```bash
cd frontend
pnpm install
pnpm dev
```

前端运行于 `http://localhost:5173`。

### 4. 登录

| 用户名 | 密码   | 角色     |
| ------ | ------ | -------- |
| admin  | 123456 | 管理员   |
| user1  | 123456 | 普通用户 |

## 代码质量检查

首次拉取后安装根目录和前端依赖：

```bash
pnpm install
pnpm --dir frontend install
```

常用检查命令：

```bash
# 前端 lint、格式检查、类型检查和生产构建，后端 Maven verify
pnpm run quality

# 仅前端质量检查
pnpm --dir frontend run quality

# 仅后端测试和静态检查
mvn -f backend/pom.xml -q verify

# 手动验证提交前 staged 文件处理
pnpm exec lint-staged --allow-empty
```

根目录 Husky 钩子会在提交前运行 `lint-staged`，对 staged 前端文件执行 Prettier 格式化和快速 lint；推送前运行完整 `pnpm run quality`。CI 在 push 和 pull request 时分别执行前端质量检查与后端 `verify`。

## 当前已实现

- 登录/退出与 Sa-Token 会话认证。
- 普通用户多明细订单新增、编辑、删除、查询、详情和状态变更，旧单商品请求保持兼容。
- 管理员全站订单查看、筛选、删除和状态处理。
- 产品列表查询，以及管理员产品新增、编辑、删除、详情和分页搜索。
- 管理员用户新增、启用/禁用、重置密码、角色调整和分页搜索。
- 订单明细单价快照、商品快照与订单金额后端汇总计算。
- 订单库存联动：创建按明细占用库存并减少可用库存，修改按商品差额调整，取消或删除待处理订单释放库存，完成订单扣减实际库存并释放占用。
- 后端集成测试覆盖认证、订单、多明细库存联动、管理员产品和用户管理。

## 目标规划

后续目标是从轻量订单 CRUD 扩展为客户中心闭环，主要模块包括：

- 客户资料、客户地址、负责人分配与转移。
- 商品分类、规格、成本价、优惠配置和敏感字段权限。
- 实际库存、占用库存、可用库存、库存流水、入库、出库、退货入库。
- 价格折扣、订单级优惠和优惠分摊。
- 优惠审批、库存例外审批、出库例外审批、金额调整审批。
- 收款、退款、应收账款、未收金额、净收款金额和财务对账。
- 出库、部分出库、运输、签收、业务完成、关闭、退货退款和售后追溯。
- 客户、商品、库存、优惠、业绩、收退款、应收款和利润报表。

## 项目结构

```text
SimpleOMS/
├── backend/            # Spring Boot 后端
├── frontend/           # Vue 3 前端
├── docs/               # 需求、设计、API、数据库、测试、部署和开发文档
├── features/           # 独立功能、修复、优化和文档整合记录
└── docker-compose.yml  # MySQL + Redis
```

## 核心文档

- `docs/architecture.md`
- `docs/设计文档/订单管理系统需求规格说明书（PRD）.md`
- `docs/设计文档/订单管理系统设计文档.md`
- `docs/设计文档/订单管理系统 API 接口文档.md`
- `docs/设计文档/订单管理系统数据库设计文档.md`
- `docs/运维文档/订单管理系统测试文档.md`
- `docs/运维文档/订单管理系统使用与部署文档.md`

## 许可证

MIT

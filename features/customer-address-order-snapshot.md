# V2-1 客户与地址基础能力

## 目标

根据 2026-06-08 最新客户中心文档，落地 V2-1 的客户、客户地址、负责人转移和订单客户地址快照能力，为后续多明细订单、库存三口径、审批和财务模块提供客户主数据基础。

## 修改范围

- 后端新增客户、客户地址、客户负责人日志实体、仓储、DTO、服务和控制器。
- 后端扩展订单实体、请求 DTO 和响应 VO，支持客户、客户地址、负责人和地址快照字段。
- 前端新增客户管理页面、客户 API 封装、客户类型定义、导航和路由。
- 前端扩展订单表单与订单详情，支持选择客户地址并展示客户地址快照。
- 文档同步更新 PRD、架构、API、数据库、前端页面说明、后端计划和开发进度。

## 核心实现

- `GET/POST/PUT /api/customers` 支持客户分页、创建和修改。
- `PATCH /api/customers/{id}/owner` 仅管理员可用，写入 `customer_owner_log`。
- `GET/POST/PUT /api/customers/{id}/addresses` 和 `PATCH /default` 支持地址维护和默认地址规则。
- 普通用户只能访问自己负责的客户；管理员可访问全量客户。
- 订单创建或修改时传入 `customerId` 和 `customerAddressId` 后，后端校验客户归属和地址归属，并保存客户名称、联系人、电话和地址快照。

## 影响范围

- 数据库新增 `customer`、`customer_address`、`customer_owner_log` 表。
- `order_info` 新增客户、地址、负责人和快照字段；旧订单字段可为空，保持向后兼容。
- 前端订单新增表单现在引导选择客户和客户地址；已有旧订单仍可查看原地址/备注。
- 当前角色仍只有 `ADMIN` 和 `USER`，`USER` 暂作为业务员使用。

## 验证方式

- `JAVA_HOME=/home/Lsk/.jdks/dragonwell-17.0.17 /home/Lsk/Jetbrains/apps/intellij-idea-ultimate/plugins/maven/lib/maven3/bin/mvn -q test`
- `pnpm run build`

## 已知限制

- 仅实现负责人分配/转移日志，尚未实现覆盖客户资料、地址、订单和库存的通用操作日志。
- 订单仍是单商品订单；单商品商品快照已在 `features/product-cost-permission-snapshot.md` 补齐，尚未实现多商品明细、优惠分摊和审批。
- 库存已使用 `inventory` 三口径和 `inventory_flow` 流水，`product.stock` 作为可用库存镜像；独立出库单和退货入库仍待后续阶段。
- 客户详情页暂未展示关联订单、收款欠款摘要和通用操作日志。

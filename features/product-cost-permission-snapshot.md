# 商品扩展、成本权限与订单商品快照

## 目标

根据 2026-06-08 最新客户中心文档，落地 V2-2 单商品范围的商品扩展与成本权限能力，为后续多明细订单、价格优惠、库存三口径和利润报表提供商品主数据与快照基础。

## 修改范围

- 后端扩展 `product`、`order_info`、商品 DTO、商品服务、商品接口和订单响应。
- 前端扩展商品管理页、商品 API 类型、订单选品弹窗、订单列表和订单详情抽屉。
- 文档同步更新 PRD、架构、API、数据库、前端页面、后端计划、开发进度和测试文档。

## 核心实现

- 商品新增 `productNo`、`category`、`spec`、`unit`、`costPrice`、`warningStock`、`discountAllowed`、`defaultDiscount`、`status` 字段。
- 管理员商品接口支持按商品编号、名称、分类、规格和描述搜索，支持 `ON_SALE`、`OFF_SALE`、`DISABLED` 状态筛选和状态变更。
- 普通 `/api/products` 仅返回上架商品，且成本价脱敏为 `null`。
- 创建订单时校验商品必须上架，并保存商品编号、名称、规格、单位、售价和成本价快照。
- 订单响应中管理员可见成本快照和利润，普通用户返回 `null`。
- 前端商品管理页支持扩展字段维护、状态筛选、上架、下架、停用、成本价展示和移动端卡片展示。

## 影响范围

- `product.stock` 仍代表当前可用库存，并已同步为 `inventory.availableStock` 的兼容镜像。
- 历史商品若 `status` 为空，服务端按上架处理。
- 历史订单商品快照字段允许为空，前端优先展示快照，缺失时回退旧商品名称。

## 验证方式

- `JAVA_HOME=/home/Lsk/.jdks/dragonwell-17.0.17 /home/Lsk/Jetbrains/apps/intellij-idea-ultimate/plugins/maven/lib/maven3/bin/mvn -q -Dtest=AdminProductIntegrationTest test`
- `pnpm run build`

## 已知限制

- 多商品订单明细已在 V2-4 落地；本记录保留 V2-2 商品主数据和成本权限的交付边界。
- 默认折扣和优惠开关已由 V2-5 价格优惠基础能力接入订单折扣与订单级优惠校验；优惠审批仍待后续阶段。
- 成本价和利润权限当前按 `ADMIN` / `USER` 粗粒度控制，尚未实现可配置字段级权限和敏感字段操作日志。
- 库存已具备实际库存、占用库存、可用库存三口径和库存流水基础能力；目标版订单确认、独立出库单和退货入库仍待后续阶段。

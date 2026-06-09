# SimpleOMS 架构说明

## 目标

SimpleOMS 当前是前后端分离的轻量级订单管理系统，稳定范围包含登录/退出、普通用户多明细订单管理、价格优惠与基础审批、客户与客户地址管理、商品扩展管理、库存三口径与流水基础能力、财务收退款与应收基础能力，以及 `ADMIN` 管理员的产品管理、库存管理、用户管理、全站订单处理和应收管理。

2026-06-08 已整合客户中心订单管理系统 PRD。后续架构目标是以订单为核心聚合，连接客户、地址、商品、库存、审批、收退款、出库、交付、退货退款、日志追溯和经营报表，形成可审计的业务闭环。

## 模块职责

| 模块 | 当前职责 | 后续扩展方向 |
| --- | --- | --- |
| `backend/` | Spring Boot API 服务，负责认证授权、业务校验、数据隔离、多明细订单、基础优惠审批、库存三口径联动、财务收退款和持久化 | 扩展独立审批中心、仓库、售后、报表、日志和完整财务对账 |
| `frontend/` | Vue 3 管理界面，负责登录态保存、路由守卫、订单工作台、客户页、商品页、库存页、应收页和管理员页面 | 扩展独立审批中心、仓库、售后、报表中心和工作台 |
| `docs/` | 稳定架构、需求、设计、接口、数据库、运维和测试说明 | 保持当前实现与目标蓝图的边界清晰 |
| `features/` | 每次功能实现、修复和优化的交付说明 | 记录客户中心扩展的阶段性交付 |

## 当前认证与权限

- 登录接口返回 Sa-Token token 和用户信息：`id`、`username`、`role`。
- `StpInterfaceImpl` 从数据库读取当前用户角色。
- 普通用户只能访问自己的订单。
- 普通用户只能访问自己负责的客户和客户地址。
- `ADMIN` 可访问 `/api/admin/products`、`/api/inventory`、`/api/admin/users`，并在 `/api/orders` 获得全站订单视角。
- `ADMIN` 可查看全量客户，并可分配或转移客户负责人。
- `ADMIN` 可查看和维护商品成本价；普通 `/api/products` 商品列表不返回成本价，订单成本价快照和利润字段仅管理员可见。
- `ADMIN` 可登记订单收款、退款并查看全站应收；普通用户只能查看自己订单的收款和退款记录。
- 被禁用用户不能登录；当前版本不主动踢出已登录 token。

## 当前领域模型

```mermaid
erDiagram
    SYS_USER ||--o{ ORDER_INFO : creates
    SYS_USER ||--o{ CUSTOMER : owns
    SYS_USER ||--o{ CUSTOMER_OWNER_LOG : operates
    CUSTOMER ||--o{ CUSTOMER_ADDRESS : has
    CUSTOMER ||--o{ CUSTOMER_OWNER_LOG : records
    CUSTOMER ||--o{ ORDER_INFO : snapshots
    CUSTOMER_ADDRESS ||--o{ ORDER_INFO : selected_by
    PRODUCT ||--o{ ORDER_INFO : summary_product
    ORDER_INFO ||--o{ ORDER_ITEM : contains
    ORDER_INFO ||--o{ PAYMENT_RECORD : paid_by
    ORDER_INFO ||--o{ REFUND_RECORD : refunded_by
    PRODUCT ||--o{ ORDER_ITEM : selected_by
    PRODUCT ||--|| INVENTORY : tracked_by
    INVENTORY ||--o{ INVENTORY_FLOW : changes

    SYS_USER {
        bigint id
        varchar username
        varchar password
        varchar role
        boolean enabled
        datetime create_time
        datetime update_time
    }

    PRODUCT {
        bigint id
        varchar product_no
        varchar name
        varchar category
        varchar spec
        varchar unit
        decimal price
        decimal cost_price
        varchar description
        int stock
        int warning_stock
        boolean discount_allowed
        decimal default_discount
        varchar status
        datetime create_time
        datetime update_time
    }

    INVENTORY {
        bigint id
        bigint product_id
        int actual_stock
        int occupied_stock
        int available_stock
        datetime create_time
        datetime update_time
    }

    INVENTORY_FLOW {
        bigint id
        varchar flow_no
        varchar flow_type
        bigint product_id
        bigint order_id
        bigint customer_id
        int before_actual_stock
        int change_actual_stock
        int after_actual_stock
        int before_occupied_stock
        int change_occupied_stock
        int after_occupied_stock
        int before_available_stock
        int change_available_stock
        int after_available_stock
        varchar remark
        datetime create_time
    }

    CUSTOMER {
        bigint id
        varchar customer_no
        varchar name
        varchar contact_name
        varchar contact_phone
        varchar level
        varchar source
        varchar region
        bigint owner_user_id
        varchar status
        varchar remark
        datetime create_time
        datetime update_time
    }

    CUSTOMER_ADDRESS {
        bigint id
        bigint customer_id
        varchar receiver_name
        varchar receiver_phone
        varchar province
        varchar city
        varchar district
        varchar detail_address
        boolean default_flag
        varchar remark
        datetime create_time
        datetime update_time
    }

    CUSTOMER_OWNER_LOG {
        bigint id
        bigint customer_id
        bigint from_owner_user_id
        bigint to_owner_user_id
        bigint operator_user_id
        varchar action_type
        varchar remark
        datetime create_time
    }

    ORDER_INFO {
        bigint id
        varchar order_no
        bigint user_id
        bigint product_id
        bigint customer_id
        bigint customer_address_id
        bigint owner_user_id
        varchar customer_name_snapshot
        varchar customer_contact_name_snapshot
        varchar customer_contact_phone_snapshot
        varchar address_snapshot
        varchar product_no_snapshot
        varchar product_name_snapshot
        varchar product_spec_snapshot
        varchar product_unit_snapshot
        decimal unit_price
        decimal cost_price_snapshot
        int quantity
        decimal original_amount
        decimal product_discount_amount
        decimal order_discount_amount
        decimal concession_amount
        decimal concession_rate
        tinyint approval_status
        varchar approval_reason
        bigint approval_operator_user_id
        varchar approval_remark
        datetime approval_time
        decimal total_amount
        varchar address
        tinyint status
        datetime create_time
        datetime update_time
    }

    ORDER_ITEM {
        bigint id
        bigint order_id
        bigint product_id
        varchar product_no_snapshot
        varchar product_name_snapshot
        varchar product_spec_snapshot
        varchar product_unit_snapshot
        decimal unit_price
        decimal cost_price_snapshot
        int quantity
        decimal discount
        decimal original_amount
        decimal product_discount_amount
        decimal order_discount_amount
        decimal line_amount
        int shipped_quantity
        int returned_quantity
        datetime create_time
        datetime update_time
    }

    PAYMENT_RECORD {
        bigint id
        bigint order_id
        varchar order_no_snapshot
        bigint customer_id
        varchar customer_name_snapshot
        decimal amount
        varchar payment_method
        varchar payment_no
        bigint operator_user_id
        varchar operator_username_snapshot
        varchar remark
        datetime create_time
    }

    REFUND_RECORD {
        bigint id
        bigint order_id
        varchar order_no_snapshot
        bigint customer_id
        varchar customer_name_snapshot
        decimal amount
        varchar refund_method
        varchar refund_no
        varchar reason
        bigint operator_user_id
        varchar operator_username_snapshot
        varchar remark
        datetime create_time
    }
```

当前 `order_info` 是订单主表，继续保留 `product_id`、`unit_price`、`quantity` 等旧字段作为首个明细和汇总摘要，真实商品行写入 `order_item`。每条订单明细保存商品编号、名称、规格、单位、单价、成本、数量、折扣、原始金额、商品优惠、订单优惠分摊、最终小计、已出库数量和已退货数量快照；订单主表保存原始金额、商品优惠、订单优惠、总让利、让利比例和最终应收金额。当订单选择客户地址时，会保存客户名称、联系人、电话和收货地址快照。`inventory` 保存实际库存、占用库存和可用库存，`inventory_flow` 保存库存变化流水；`product.stock` 继续表示当前可用库存，并作为旧产品接口的兼容镜像。`payment_record` 和 `refund_record` 分别保存收款、退款事实记录，订单详情和应收列表按订单金额、收款合计、退款合计实时计算净收款、未收金额和支付状态。

## 当前业务规则

- 新建订单状态为待处理(0)，后续只能流转到已完成(1)或已取消(2)。
- 已完成和已取消为终态，不能再次流转；已取消订单可删除，已完成订单不可删除。
- 普通用户的订单查询、详情、修改、删除和状态变更必须校验归属。
- 管理员可查看全站订单，可删除任意待处理或已取消订单，可完成/取消任意待处理订单。
- 修改订单内容仍限订单所属用户本人，管理员不代替普通用户修改订单数量或地址。
- 创建待处理订单会按订单明细逐商品增加占用库存并减少可用库存；修改待处理订单明细按商品差额调整占用和可用；取消或删除待处理订单释放占用并恢复可用；完成订单逐商品扣减实际库存并释放占用，可用库存保持不变。
- `product.stock` 与 `inventory.available_stock` 同步；管理员编辑商品库存会按目标可用库存反推实际库存并写入库存调整流水。
- 入库增加实际库存和可用库存；库存调整以调整后实际库存为准，若实际库存小于占用库存则拒绝。
- 订单写操作在事务内通过订单行、产品行和库存行串行化，降低并发重复调整与超卖风险。
- 商品状态支持上架、下架和停用；只有上架商品可出现在普通商品列表并用于创建订单。
- 管理员可维护商品编号、分类、规格、单位、成本价、库存预警值、优惠开关、默认折扣和状态；商品编号为空时由后端生成。
- 订单金额由后端使用 `BigDecimal` 计算：明细原价为单价快照乘数量，商品折扣范围为 0 到 1；不可优惠商品不能设置商品折扣，也不参与订单级优惠分摊；订单级优惠按可优惠明细折扣后金额占比分摊，尾差计入最后一条可优惠明细。
- 当前基础审批规则为总让利比例超过 20.00% 时自动进入待审批；`ADMIN` 可在订单详情或全站订单页审批通过/拒绝，待审批或已拒绝订单不可完成，用户调整优惠后会重新计算审批状态。
- 创建订单时按明细写入商品快照和成本快照；商品后续改名、改价、改成本或改规格不影响历史订单展示和管理员利润计算。
- `ADMIN` 可为未取消订单登记收款；收款和退款金额必须大于 0，收款流水号和退款流水号各自唯一。
- 退款基于当前净收款金额校验，退款金额不能超过已收款减已退款后的净额。
- 订单财务汇总按 `total_amount`、`payment_record` 合计和 `refund_record` 合计实时计算，支付状态包括未收款、部分收款、已收齐和超收。
- 已有收款或退款记录的订单不允许物理删除，避免财务记录失去订单上下文。
- 客户由当前负责人归属，普通用户只能维护自己负责的客户；管理员可查看全量客户、创建客户时指定负责人、转移负责人。
- 客户地址支持多个地址，每次设置默认地址会清除同客户下其他默认标记，保证最多一个默认地址。
- 使用客户地址创建订单时，后端校验客户归属与地址归属，并将客户和地址信息写入订单快照；客户或地址后续修改不影响历史订单展示。

## 当前前端数据流

- `frontend/src/stores/auth.ts` 保存 token 和用户信息。
- `frontend/src/router/index.ts` 通过 `requiresAuth` 与 `requiresAdmin` 做路由守卫。
- `frontend/src/api/client.ts` 自动携带 token，收到 401 后清空本地登录态并跳转登录页。
- 管理员页面位于 `frontend/src/views/admin/`，使用 TDesign 表格、筛选、弹窗、加载、空状态和错误状态。
- 客户管理页面位于 `frontend/src/views/CustomerListView.vue`，普通用户看到自己负责的客户，管理员可筛选负责人并转移客户。
- 产品管理页支持商品关键词与状态筛选，维护商品扩展字段、成本价、优惠配置和上下架状态。
- 库存管理页支持管理员查看库存三口径、库存预警、入库、库存调整和库存流水。
- 订单弹窗支持选择客户、客户地址、多条商品明细、明细折扣和订单级优惠；选品下拉展示商品编号、规格、单位和优惠标记但不展示成本价；订单详情抽屉展示客户、地址、逐条商品快照、优惠分摊、总让利、审批状态和财务汇总，管理员可看到成本快照与利润、处理待审批订单并登记收款/退款。
- 全站订单页展示回款状态并提供收款、退款入口；应收管理页支持管理员按关键词和客户 ID 筛选订单应收、净收款和未收金额，并在列表内登记收款或退款。

## 客户中心目标架构

```mermaid
flowchart LR
    User["用户与角色"] --> Customer["客户与地址"]
    Customer --> Order["订单聚合"]
    Product["商品与价格"] --> Order
    Inventory["库存三口径"] --> Order
    Order --> Approval["审批"]
    Order --> Payment["收款/退款/应收"]
    Order --> Shipment["出库/交付"]
    Order --> AfterSale["退货/售后调整"]
    Approval --> Audit["日志追溯"]
    Payment --> Reports["经营报表"]
    Shipment --> Reports
    AfterSale --> Reports
    Inventory --> Reports
```

目标版本建议将订单作为核心聚合，拆分以下边界：

- **客户域**：客户资料、客户地址、负责人分配和转移；订单保存地址快照。
- **商品域**：商品资料、分类、规格、标准售价、成本价、优惠配置；订单明细保存商品快照。
- **库存域**：实际库存、占用库存、可用库存、库存流水、入库、出库、退货入库和库存调整。
- **订单域**：订单主表、订单明细、价格计算、折扣、优惠分摊、订单状态、支付状态、出库状态、退货状态和交付状态。
- **审批域**：优惠审批、库存例外审批、出库例外审批、金额调整审批。
- **财务域**：支付方式、结算方式、收款、退款、调整后应收、净收款、未收金额、对账。
- **仓库域**：待出库、部分出库、出库记录、交付、签收。
- **售后域**：退货单、退货入库、退款、售后金额调整。
- **审计与报表域**：操作日志、状态变更日志、库存流水追溯、客户/商品/库存/优惠/业绩/财务/利润报表。

## 状态设计演进

当前订单状态较简洁：

```mermaid
stateDiagram-v2
    [*] --> 待处理
    待处理 --> 已完成
    待处理 --> 已取消
    已完成 --> [*]
    已取消 --> [*]
```

目标版本需要拆分主状态和并行状态，避免单一状态承载过多含义：

- 主状态：待确认、已确认、已取消、业务完成、已关闭。
- 审批状态：无需审批、待审批、已通过、已拒绝。
- 支付状态：未收款、部分收款、已收齐、超收。
- 出库状态：未出库、部分出库、已出库。
- 退货状态：无退货、部分退货、全部退货。
- 交付状态：未交付、运输中、已签收。

## 数据一致性原则

- 当前版本以单库事务保护订单、产品和库存三口径的联动。
- 目标版本中，订单确认、库存占用、出库扣减、取消释放和退货入库必须在同一业务事务或可补偿流程中保持一致。
- 收款、退款、调整后应收、净收款和未收金额必须能由明细记录重新计算校验。
- 快照数据不可随主数据变更而改变，尤其是客户地址、商品名称、规格、售价和成本价。
- 审批、收款、退款、库存流水、退货记录和日志必须独立保存，不覆盖历史记录。

## 测试策略

- 后端集成测试使用 H2 内存数据库。
- test profile 使用内存 Sa-Token DAO，避免测试依赖 Redis。
- `BaseIntegrationTest` 使用 `WebEnvironment.MOCK` 和 `MockMvc`，不启动真实端口。
- 前端通过 `pnpm run build` 执行类型检查和生产构建。
- 客户中心扩展优先补齐金额、库存、状态、审批和权限测试，再扩展报表测试。

## 已知限制

- 当前已具备客户、客户地址和负责人转移记录，但仍无通用操作审计日志。
- 当前已支持订单多明细、商品快照、基础优惠审批、收款、退款和应收列表，仍无独立出库单、退货、对账和报表。
- 当前仅有 `ADMIN` / `USER` 两类角色，未区分业务员、财务人员、仓库人员及细粒度权限。
- 当前成本价和利润权限以 `ADMIN` / `USER` 粗粒度控制，尚未实现可配置字段级权限和敏感字段操作日志。
- 当前财务基础能力以订单 `total_amount` 作为应收口径，尚未实现结算方式、调整后应收、金额调整审批、财务对账和收退款报表。
- 当前库存三口径已建立，但待处理订单创建即占用库存；目标版“待确认 → 已确认”确认占用、独立出库单、部分出库和退货入库仍待实现。
- 当前已支持基础商品折扣、订单级优惠分摊、让利比例计算和固定阈值优惠审批，但尚未实现用户/角色可配置让利权限、多级审批、独立审批中心和审批日志流。
- 禁用用户不会立即踢出已有 token。
- 订单表没有独立库存占用标记；已有历史订单启用库存三口径前需要人工对账。

# 客户中心订单管理系统 API 接口文档

| 文档版本 | 修改日期 | 修改人 | 修改说明 |
| --- | --- | --- | --- |
| V1.0 | 2026-06-05 | - | 初稿，接口定义 |
| V1.2 | 2026-06-06 | - | 补充管理员产品管理、用户管理和全站订单权限 |
| V1.3 | 2026-06-07 | - | 补充订单库存联动与库存不足错误 |
| V2.0 | 2026-06-08 | - | 整合客户中心目标接口规划 |
| V2.1 | 2026-06-08 | - | 实现客户、地址、负责人转移与订单地址快照接口 |
| V2.2 | 2026-06-08 | - | 实现商品扩展字段、状态管理、成本脱敏和订单商品快照 |
| V2.3 | 2026-06-08 | - | 实现库存三口径、入库、调整和库存流水接口 |
| V2.4 | 2026-06-08 | - | 实现订单多明细、明细商品快照和多商品库存联动 |
| V2.5 | 2026-06-08 | - | 实现商品折扣、订单级优惠、优惠分摊和让利字段 |
| V2.6 | 2026-06-08 | - | 实现固定阈值优惠审批基础接口 |
| V2.7 | 2026-06-09 | - | 实现财务收退款与应收基础接口 |

---

> **范围说明**：第 1-4 节描述当前已实现 API；第 5 节为 V2.0 目标接口规划。当前已实现客户与地址基础接口、负责人转移、订单客户地址快照、商品扩展字段、商品状态管理、成本脱敏、多明细订单商品快照、商品折扣、订单级优惠分摊、固定阈值优惠审批、库存三口径、入库、库存调整、库存流水、收款、退款和应收基础查询；独立审批中心、完整财务对账、独立出库、退货、报表等接口仍为后续规划。

## 1. 通用规范

### 1.1 基础信息

- Base URL：`http://localhost:8080/api`
- 请求格式：`application/json`
- 响应格式：`application/json`
- 字符编码：UTF-8

### 1.2 认证

- 采用 Sa-Token 认证。
- 登录成功后返回 `token`。
- 除登录接口外，所有业务接口需要携带 token。
- 前端当前优先使用 `Authorization: Bearer {token}`，也可按 Sa-Token 配置使用 `satoken: {token}`。
- 未认证或 token 过期返回 `code: 401`。
- 管理员接口要求角色为 `ADMIN`，非管理员返回 `code: 403`。

### 1.3 统一响应结构

```json
{
  "code": 200,
  "message": "操作成功",
  "data": {}
}
```

| 字段 | 类型 | 说明 |
| --- | --- | --- |
| code | int | 业务状态码 |
| message | string | 成功或错误提示 |
| data | any | 返回数据，可能为对象、数组、分页对象或 null |

### 1.4 常见业务状态码

| code | 含义 |
| --- | --- |
| 200 | 请求成功 |
| 400 | 请求参数错误 |
| 401 | 未登录、token 失效或用户名/密码错误 |
| 403 | 无权限操作 |
| 404 | 资源不存在 |
| 409 | 业务冲突 |
| 500 | 服务器内部错误 |

## 2. 当前已实现接口

### 2.1 认证模块

| 方法 | 路径 | 认证 | 说明 |
| --- | --- | --- | --- |
| POST | `/auth/login` | 无 | 登录，返回 token 和用户信息 |
| POST | `/auth/logout` | 登录 | 退出登录，使 token 失效 |

#### 登录请求

```json
{
  "username": "admin",
  "password": "123456"
}
```

#### 登录成功响应

```json
{
  "code": 200,
  "message": "登录成功",
  "data": {
    "token": "satoken-xxxx",
    "user": {
      "id": 1,
      "username": "admin",
      "role": "ADMIN"
    }
  }
}
```

### 2.2 产品模块

| 方法 | 路径 | 认证 | 说明 |
| --- | --- | --- | --- |
| GET | `/products` | 登录 | 查询可售商品，供订单下拉选择 |
| GET | `/admin/products` | `ADMIN` | 管理员分页查询产品 |
| GET | `/admin/products/{id}` | `ADMIN` | 管理员查看产品详情 |
| POST | `/admin/products` | `ADMIN` | 管理员新增产品 |
| PUT | `/admin/products/{id}` | `ADMIN` | 管理员修改产品 |
| PATCH | `/admin/products/{id}/status` | `ADMIN` | 管理员上架、下架或停用商品 |
| DELETE | `/admin/products/{id}` | `ADMIN` | 管理员删除未被订单引用的产品 |

#### 产品字段

| 字段 | 类型 | 说明 |
| --- | --- | --- |
| id | long | 产品 ID |
| productNo | string | 商品编号；管理员创建时可留空由后端生成 |
| name | string | 产品名称 |
| category | string | 商品分类 |
| spec | string | 规格型号 |
| unit | string | 单位 |
| price | decimal | 单价 |
| costPrice | decimal | 成本价；仅管理员接口返回，普通 `/products` 返回 `null` |
| description | string | 描述 |
| stock | int | 当前可用库存 |
| warningStock | int | 库存预警值 |
| discountAllowed | boolean | 是否允许优惠 |
| defaultDiscount | decimal | 默认折扣，范围 0 到 1 |
| status | string | `ON_SALE` 上架、`OFF_SALE` 下架、`DISABLED` 停用 |
| statusText | string | 状态文案 |
| createTime | string | 创建时间 |
| updateTime | string | 更新时间 |

普通 `GET /products` 仅返回上架商品，且成本价脱敏为 `null`；管理员接口返回全量字段。

#### 管理员产品查询参数

| 字段 | 类型 | 必填 | 说明 |
| --- | --- | --- | --- |
| page | int | 否 | 页码，从 1 开始，默认 1 |
| size | int | 否 | 每页条数，默认 10 |
| keyword | string | 否 | 商品编号、名称、分类、规格或描述模糊匹配 |
| status | string | 否 | `ON_SALE`、`OFF_SALE`、`DISABLED` |

#### 新增/修改产品请求

```json
{
  "productNo": "KB-001",
  "name": "机械键盘",
  "category": "办公外设",
  "spec": "87键 茶轴",
  "unit": "把",
  "price": 399.00,
  "costPrice": 260.00,
  "stock": 100,
  "warningStock": 10,
  "discountAllowed": true,
  "defaultDiscount": 1.00,
  "status": "ON_SALE",
  "description": "办公外设"
}
```

规则：

- `name` 必填，最长 100 字符。
- `productNo` 最长 32 字符；创建时为空则后端自动生成，重复返回 `409`。
- `category` 最长 50 字符，`spec` 最长 100 字符，`unit` 最长 20 字符。
- `price` 不小于 0。
- `costPrice` 不小于 0。
- `stock` 不小于 0。
- `warningStock` 不小于 0。
- `defaultDiscount` 范围为 0 到 1；创建/编辑订单明细未传 `discount` 时，允许优惠商品默认使用该折扣，空值按 `1.00` 处理。
- 只有 `ON_SALE` 商品可被普通用户查询和创建订单；下架或停用商品创建订单返回 `409`。
- `description` 最长 500 字符。
- 已被订单引用的产品不可删除，返回 `409`。

#### 商品状态变更请求

```json
{
  "status": "OFF_SALE"
}
```

### 2.3 用户管理模块

| 方法 | 路径 | 认证 | 说明 |
| --- | --- | --- | --- |
| GET | `/admin/users` | `ADMIN` | 分页查询用户 |
| POST | `/admin/users` | `ADMIN` | 新增用户 |
| PATCH | `/admin/users/{id}/enabled` | `ADMIN` | 启用或禁用用户 |
| PATCH | `/admin/users/{id}/password` | `ADMIN` | 重置用户密码 |
| PATCH | `/admin/users/{id}/role` | `ADMIN` | 调整用户角色 |

#### 用户查询参数

| 字段 | 类型 | 必填 | 说明 |
| --- | --- | --- | --- |
| page | int | 否 | 页码，从 1 开始，默认 1 |
| size | int | 否 | 每页条数，默认 10 |
| username | string | 否 | 用户名模糊匹配 |
| role | string | 否 | `ADMIN` 或 `USER` |
| enabled | boolean | 否 | 是否启用 |

#### 用户字段

| 字段 | 类型 | 说明 |
| --- | --- | --- |
| id | long | 用户 ID |
| username | string | 用户名 |
| role | string | `ADMIN` 或 `USER` |
| enabled | boolean | 是否启用 |
| createTime | string | 创建时间 |
| updateTime | string | 更新时间 |

规则：

- 用户名唯一。
- 密码使用 BCrypt 存储。
- 禁用用户不能登录。
- 管理员不能禁用自己，也不能将自己的角色调整为 `USER`。

### 2.4 订单模块

| 方法 | 路径 | 认证 | 说明 |
| --- | --- | --- | --- |
| GET | `/orders` | 登录 | 分页查询订单；普通用户自动过滤自己，管理员可查询全站 |
| GET | `/orders/{id}` | 登录 | 查询订单详情 |
| POST | `/orders` | 登录 | 创建订单，可选择客户地址、明细折扣和订单级优惠并保存快照 |
| PUT | `/orders/{id}` | 登录 | 修改订单明细、明细折扣、订单级优惠、地址和客户地址快照 |
| DELETE | `/orders/{id}` | 登录 | 删除待处理或已取消订单 |
| PATCH | `/orders/{id}/status` | 登录 | 将待处理订单变更为已完成或已取消 |
| PATCH | `/orders/{id}/approval` | `ADMIN` | 审批通过或拒绝待审批订单优惠 |

#### 订单查询参数

| 字段 | 类型 | 必填 | 说明 |
| --- | --- | --- | --- |
| page | int | 否 | 页码，从 1 开始，默认 1 |
| size | int | 否 | 每页条数，默认 10 |
| productName | string | 否 | 产品名称模糊匹配，匹配订单主表摘要和订单明细商品快照 |
| status | int | 否 | 0 待处理、1 已完成、2 已取消 |
| startTime | string | 否 | 开始时间，格式 `yyyy-MM-dd HH:mm:ss` |
| endTime | string | 否 | 结束时间，格式 `yyyy-MM-dd HH:mm:ss` |
| userId | long | 否 | 仅管理员可用 |
| username | string | 否 | 仅管理员可用 |

#### 订单字段

| 字段 | 类型 | 说明 |
| --- | --- | --- |
| id | long | 订单 ID |
| orderNo | string | 订单编号 |
| userId | long | 下单用户 ID |
| username | string | 下单用户名 |
| productId | long | 首个明细产品 ID，兼容旧列表字段 |
| productName | string | 首个明细当前产品名称，兼容旧列表字段 |
| productNoSnapshot | string | 首个明细下单时商品编号快照 |
| productNameSnapshot | string | 首个明细下单时商品名称快照 |
| productSpecSnapshot | string | 首个明细下单时规格型号快照 |
| productUnitSnapshot | string | 首个明细下单时单位快照 |
| customerId | long | 客户 ID，旧订单可为空 |
| customerName | string | 当前客户名称，旧订单可为空 |
| customerAddressId | long | 客户地址 ID，旧订单可为空 |
| ownerUserId | long | 订单负责人 ID，旧订单可为空 |
| ownerUsername | string | 订单负责人用户名，旧订单可为空 |
| customerNameSnapshot | string | 下单时客户名称快照 |
| customerContactNameSnapshot | string | 下单时客户联系人快照 |
| customerContactPhoneSnapshot | string | 下单时客户电话快照 |
| addressSnapshot | string | 下单时客户地址快照 |
| unitPrice | decimal | 首个明细下单单价快照，兼容旧列表字段 |
| costPriceSnapshot | decimal | 首个明细下单成本价快照；仅管理员可见，普通用户返回 `null` |
| profitAmount | decimal | 订单利润金额；仅管理员可见，普通用户返回 `null` |
| quantity | int | 订单总数量 |
| itemCount | int | 商品明细行数 |
| items | array | 订单明细列表 |
| originalAmount | decimal | 原始金额合计，按明细单价快照 × 数量汇总 |
| productDiscountAmount | decimal | 商品折扣优惠合计 |
| orderDiscountAmount | decimal | 订单级优惠金额 |
| concessionAmount | decimal | 总让利金额，等于原始金额合计 - 最终总金额 |
| concessionRate | decimal | 总让利比例，保留 4 位小数 |
| totalAmount | decimal | 最终总金额 |
| receivedAmount | decimal | 收款金额合计 |
| refundedAmount | decimal | 退款金额合计 |
| netReceivedAmount | decimal | 净收款金额，等于收款合计 - 退款合计 |
| unpaidAmount | decimal | 未收金额，等于最终总金额 - 净收款金额，小于 0 时按 0 返回 |
| paymentStatus | string | 支付状态：`UNPAID`、`PARTIAL`、`PAID`、`OVERPAID` |
| paymentStatusText | string | 支付状态文案 |
| approvalStatus | int | 审批状态：0 无需审批、1 待审批、2 已通过、3 已拒绝 |
| approvalStatusText | string | 审批状态文案 |
| approvalReason | string | 审批触发原因 |
| approvalOperatorUserId | long | 审批处理人 ID |
| approvalOperatorUsername | string | 审批处理人用户名 |
| approvalRemark | string | 审批备注 |
| approvalTime | string | 审批处理时间 |
| address | string | 收货地址/备注 |
| status | int | 状态值 |
| statusText | string | 状态文案 |
| createTime | string | 创建时间 |
| updateTime | string | 更新时间 |

#### 订单明细字段

| 字段 | 类型 | 说明 |
| --- | --- | --- |
| id | long | 明细 ID |
| productId | long | 产品 ID |
| productName | string | 当前产品名称 |
| productNoSnapshot | string | 下单时商品编号快照 |
| productNameSnapshot | string | 下单时商品名称快照 |
| productSpecSnapshot | string | 下单时规格型号快照 |
| productUnitSnapshot | string | 下单时单位快照 |
| unitPrice | decimal | 下单单价快照 |
| costPriceSnapshot | decimal | 下单成本价快照；仅管理员可见，普通用户返回 `null` |
| profitAmount | decimal | 明细利润；仅管理员可见，普通用户返回 `null` |
| quantity | int | 明细数量 |
| discount | decimal | 明细折扣，范围 0 到 1；未传时使用商品默认折扣或 `1.00` |
| originalAmount | decimal | 明细原始金额 |
| productDiscountAmount | decimal | 明细商品折扣优惠金额 |
| orderDiscountAmount | decimal | 分摊到该明细的订单级优惠金额 |
| lineAmount | decimal | 明细最终小计，已扣减商品折扣和订单优惠分摊 |
| shippedQuantity | int | 已出库数量，当前固定为 `0` |
| returnedQuantity | int | 已退货数量，当前固定为 `0` |
| createTime | string | 创建时间 |
| updateTime | string | 更新时间 |

#### 创建订单请求

```json
{
  "customerId": 1,
  "customerAddressId": 1,
  "items": [
    { "productId": 1, "quantity": 2, "discount": 0.90 },
    { "productId": 2, "quantity": 1 }
  ],
  "orderDiscountAmount": 10.00,
  "address": "补充备注"
}
```

规则：

- 新订单归属于当前登录用户。
- `items` 至少包含一条明细，明细数量必须大于 0，同一订单内产品不可重复；为兼容旧客户端，仍支持 `productId + quantity` 单商品请求，旧请求折扣按 `1.00` 处理。
- 明细 `discount` 范围为 0 到 1；不允许优惠的商品不能设置小于 `1.00` 的折扣。
- 后端按明细单价快照、数量和折扣计算商品折扣后金额，再将 `orderDiscountAmount` 只分摊到允许优惠的商品明细；订单优惠不能小于 0，不能超过可优惠商品折扣后金额。
- 若订单中不存在可优惠商品，则不得设置订单级优惠；分摊尾差计入最后一条可优惠明细。
- 当前基础规则中，总让利比例超过 20.00% 时订单 `approvalStatus=1` 待审批；待审批或已拒绝订单不可标记完成。
- 创建时按明细商品占用库存并减少可用库存，任一商品库存不足返回 `409`。
- 创建时仅允许选择上架商品；下架或停用商品返回 `409`。
- 创建时逐明细保存商品编号、名称、规格、单位、单价和成本价快照；商品资料后续修改不影响历史订单。
- 传入 `customerId` 时必须同时传入 `customerAddressId`，后端校验客户归属和地址归属。
- 使用客户地址创建订单时，后端保存客户名称、联系人、联系电话和地址快照；客户或地址后续修改不影响历史订单。
- 管理员也不代替其他用户创建订单。

#### 修改订单请求

```json
{
  "customerId": 1,
  "customerAddressId": 1,
  "items": [
    { "productId": 1, "quantity": 1, "discount": 0.95 },
    { "productId": 3, "quantity": 2 }
  ],
  "orderDiscountAmount": 5.00,
  "address": "补充备注"
}
```

规则：

- 仅订单所属用户可修改。
- 仅待处理订单可修改。
- 可修改商品明细、明细折扣、订单级优惠、地址/备注和客户地址快照，不可修改所属用户。
- 明细变化按商品维度计算新旧数量差额并调整占用库存，库存不足返回 `409`。
- 仅修改 `orderDiscountAmount` 时沿用订单明细快照价和明细折扣，不使用商品当前价格重算历史订单。
- 修改明细折扣或订单优惠后会重新计算审批状态；让利回到阈值内时恢复为无需审批。
- 为兼容旧客户端，未传 `items` 但传入 `quantity` 时按首个明细/旧主表商品修改数量。

#### 优惠审批请求

```json
{
  "action": "APPROVE",
  "remark": "同意本次优惠"
}
```

规则：

- 仅管理员可审批，普通用户返回 `403`。
- `action` 仅支持 `APPROVE` 或 `REJECT`。
- 仅待处理且 `approvalStatus=1` 的订单可审批，否则返回 `409`。
- 审批通过后订单可继续标记完成；审批拒绝后订单不可完成，需业务员调整优惠后重新触发审批。
- `remark` 最长 255 字符，可为空。

### 2.5 客户与地址模块

| 方法 | 路径 | 认证 | 说明 |
| --- | --- | --- | --- |
| GET | `/customers` | 登录 | 客户分页查询；普通用户仅返回自己负责的客户，管理员可筛选负责人 |
| POST | `/customers` | 登录 | 新增客户；管理员可指定负责人，普通用户默认归属自己 |
| GET | `/customers/{id}` | 登录 | 客户详情，包含地址列表和负责人历史 |
| PUT | `/customers/{id}` | 登录 | 修改客户资料 |
| PATCH | `/customers/{id}/owner` | 管理员 | 分配或转移客户负责人 |
| GET | `/customers/{id}/addresses` | 登录 | 查询客户地址 |
| POST | `/customers/{id}/addresses` | 登录 | 新增客户地址 |
| PUT | `/customers/{id}/addresses/{addressId}` | 登录 | 修改客户地址 |
| PATCH | `/customers/{id}/addresses/{addressId}/default` | 登录 | 设置默认地址 |

#### 客户查询参数

| 字段 | 类型 | 必填 | 说明 |
| --- | --- | --- | --- |
| page | int | 否 | 页码，从 1 开始，默认 1 |
| size | int | 否 | 每页条数，默认 10，最大 100 |
| keyword | string | 否 | 客户编号、名称、联系人或电话模糊匹配 |
| ownerUserId | long | 否 | 仅管理员可用 |
| level | string | 否 | 客户等级 |
| status | string | 否 | `ACTIVE` 正常、`DISABLED` 停用 |
| region | string | 否 | 地区模糊匹配 |

#### 新增/修改客户请求

```json
{
  "name": "杭州星河贸易",
  "contactName": "李四",
  "contactPhone": "13811112222",
  "level": "VIP",
  "source": "展会",
  "region": "浙江杭州",
  "ownerUserId": 2,
  "status": "ACTIVE",
  "remark": "重点跟进"
}
```

#### 新增/修改客户地址请求

```json
{
  "receiverName": "王五",
  "receiverPhone": "13900000000",
  "province": "浙江省",
  "city": "杭州市",
  "district": "西湖区",
  "detailAddress": "文三路 100 号",
  "defaultFlag": true,
  "remark": "工作日配送"
}
```

规则：

- 每个客户最多一个默认地址。
- 普通用户只能操作自己负责的客户和地址。
- 管理员转移负责人会写入 `customer_owner_log`。

#### 状态变更请求

```json
{
  "status": 1
}
```

规则：

- 仅待处理订单可变更状态。
- 目标状态仅支持 `1` 已完成或 `2` 已取消。
- 变更为已取消会回补产品库存。
- 变更为已完成保持库存扣减结果。
- 管理员可处理任意用户待处理订单。

### 2.6 库存模块

当前库存接口仅 `ADMIN` 可访问。当前轻量订单流程中，待处理订单创建即占用库存；完成订单扣减实际库存并释放占用库存。`product.stock` 与 `availableStock` 保持同步。

| 方法 | 路径 | 认证 | 说明 |
| --- | --- | --- | --- |
| GET | `/inventory` | `ADMIN` | 库存三口径分页查询 |
| POST | `/inventory/inbound` | `ADMIN` | 商品入库 |
| POST | `/inventory/adjustments` | `ADMIN` | 库存调整 |
| GET | `/inventory/flows` | `ADMIN` | 库存流水分页查询 |

#### 库存查询参数

| 字段 | 类型 | 必填 | 说明 |
| --- | --- | --- | --- |
| page | int | 否 | 页码，从 1 开始，默认 1 |
| size | int | 否 | 每页条数，默认 10 |
| productId | long | 否 | 商品 ID 精确筛选 |
| keyword | string | 否 | 商品编号、名称、分类或规格模糊匹配 |
| warningOnly | boolean | 否 | 是否仅查看可用库存低于或等于预警库存的商品 |

#### 库存字段

| 字段 | 类型 | 说明 |
| --- | --- | --- |
| id | long | 库存 ID |
| productId | long | 商品 ID |
| productNo | string | 商品编号 |
| productName | string | 商品名称 |
| category / spec / unit | string | 分类、规格、单位 |
| warningStock | int | 商品预警库存 |
| productStatus / productStatusText | string | 商品状态 |
| actualStock | int | 实际库存 |
| occupiedStock | int | 占用库存 |
| availableStock | int | 可用库存 |
| warning | boolean | 是否触发库存预警 |
| createTime / updateTime | string | 创建与更新时间 |

#### 入库请求

```json
{
  "productId": 1,
  "quantity": 10,
  "remark": "采购入库"
}
```

规则：

- `quantity` 必须大于 0。
- 入库增加实际库存和可用库存，并同步增加 `product.stock`。
- 入库成功写入 `INBOUND` 库存流水。

#### 库存调整请求

```json
{
  "productId": 1,
  "actualStock": 90,
  "remark": "盘点调整"
}
```

规则：

- `actualStock` 为调整后的实际库存，不能小于 0。
- 调整后实际库存不能小于当前占用库存，否则返回 `409`。
- 调整后可用库存 = 调整后实际库存 - 当前占用库存，并同步到 `product.stock`。
- 调整成功写入 `ADJUSTMENT` 库存流水。

#### 库存流水查询参数

| 字段 | 类型 | 必填 | 说明 |
| --- | --- | --- | --- |
| page | int | 否 | 页码，从 1 开始，默认 1 |
| size | int | 否 | 每页条数，默认 10 |
| productId | long | 否 | 商品 ID |
| flowType | string | 否 | `INBOUND`、`ADJUSTMENT`、`ORDER_OCCUPY`、`ORDER_OCCUPY_ADJUST`、`ORDER_RELEASE`、`OUTBOUND`、`RETURN_INBOUND` |
| orderNo | string | 否 | 订单编号模糊匹配 |
| startTime / endTime | string | 否 | 创建时间范围，格式 `yyyy-MM-dd HH:mm:ss` |

#### 库存流水字段

| 字段 | 类型 | 说明 |
| --- | --- | --- |
| id | long | 流水 ID |
| flowNo | string | 流水编号 |
| flowType / flowTypeText | string | 流水类型与文案 |
| productId / productNoSnapshot / productNameSnapshot | long/string | 商品追溯信息 |
| orderId / orderNoSnapshot | long/string | 订单追溯信息，可为空 |
| customerId / customerNameSnapshot | long/string | 客户追溯信息，可为空 |
| operatorUserId / operatorUsernameSnapshot | long/string | 操作人追溯信息 |
| beforeActualStock / changeActualStock / afterActualStock | int | 实际库存变动前、变动量、变动后 |
| beforeOccupiedStock / changeOccupiedStock / afterOccupiedStock | int | 占用库存变动前、变动量、变动后 |
| beforeAvailableStock / changeAvailableStock / afterAvailableStock | int | 可用库存变动前、变动量、变动后 |
| remark | string | 备注 |
| createTime | string | 创建时间 |

### 2.7 财务基础模块

#### 登记收款

```http
POST /api/orders/{id}/payments
```

仅 `ADMIN` 可用。已取消订单不能登记收款。

请求体：

| 字段 | 类型 | 必填 | 说明 |
| --- | --- | --- | --- |
| amount | decimal | 是 | 收款金额，必须大于 0 |
| paymentMethod | string | 是 | 收款方式，最多 30 个字符 |
| paymentNo | string | 否 | 收款流水号，最多 64 个字符；非空时全局唯一 |
| remark | string | 否 | 备注，最多 500 个字符 |

#### 查询订单收款记录

```http
GET /api/orders/{id}/payments
```

`ADMIN` 可查看任意订单；普通用户只能查看自己订单的收款记录。

#### 登记退款

```http
POST /api/orders/{id}/refunds
```

仅 `ADMIN` 可用。退款金额不能超过当前净收款金额。

请求体：

| 字段 | 类型 | 必填 | 说明 |
| --- | --- | --- | --- |
| amount | decimal | 是 | 退款金额，必须大于 0 |
| refundMethod | string | 是 | 退款方式，最多 30 个字符 |
| refundNo | string | 否 | 退款流水号，最多 64 个字符；非空时全局唯一 |
| reason | string | 否 | 退款原因，最多 255 个字符 |
| remark | string | 否 | 备注，最多 500 个字符 |

#### 查询订单退款记录

```http
GET /api/orders/{id}/refunds
```

`ADMIN` 可查看任意订单；普通用户只能查看自己订单的退款记录。

#### 应收款查询

```http
GET /api/receivables
```

仅 `ADMIN` 可用，返回分页订单应收汇总。

查询参数：

| 字段 | 类型 | 必填 | 说明 |
| --- | --- | --- | --- |
| page | int | 否 | 页码，从 1 开始，默认 1 |
| size | int | 否 | 每页条数，默认 10 |
| customerId | long | 否 | 客户 ID |
| keyword | string | 否 | 订单号、客户快照、商品快照或用户名模糊匹配 |

#### 财务记录字段

| 字段 | 类型 | 说明 |
| --- | --- | --- |
| id | long | 记录 ID |
| orderId | long | 订单 ID |
| orderNoSnapshot | string | 订单编号快照 |
| customerId | long | 客户 ID，可为空 |
| customerNameSnapshot | string | 客户名称快照 |
| amount | decimal | 收款或退款金额 |
| paymentMethod / refundMethod | string | 收款或退款方式 |
| paymentNo / refundNo | string | 收款或退款流水号 |
| reason | string | 退款原因，仅退款记录返回 |
| operatorUserId | long | 操作人 ID |
| operatorUsernameSnapshot | string | 操作人用户名快照 |
| remark | string | 备注 |
| createTime | string | 创建时间 |

#### 应收记录字段

| 字段 | 类型 | 说明 |
| --- | --- | --- |
| orderId / orderNo | long/string | 订单 ID 与编号 |
| userId / username | long/string | 下单用户 |
| customerId / customerNameSnapshot | long/string | 客户信息，可为空 |
| orderStatus / orderStatusText | int/string | 当前订单状态 |
| receivableAmount | decimal | 当前应收金额，取订单最终总金额 |
| receivedAmount | decimal | 收款金额合计 |
| refundedAmount | decimal | 退款金额合计 |
| netReceivedAmount | decimal | 净收款金额 |
| unpaidAmount | decimal | 未收金额 |
| paymentStatus / paymentStatusText | string | 支付状态与文案 |
| orderCreateTime / orderUpdateTime | string | 订单创建与更新时间 |

## 3. 当前分页响应

分页接口返回：

```json
{
  "records": [],
  "total": 0,
  "size": 10,
  "current": 1,
  "pages": 0
}
```

## 4. 当前错误场景

| code | 常见场景 |
| --- | --- |
| 400 | 参数校验失败、状态值非法 |
| 401 | 未登录、token 过期、token 无效、用户名或密码错误 |
| 403 | 订单不属于当前用户、非管理员访问管理员接口、用户已禁用 |
| 404 | 订单不存在、产品不存在或用户不存在 |
| 409 | 订单状态不允许、产品库存不足、实际库存不足、实际库存小于占用库存、商品不可下单、产品已被订单引用、商品编号重复、用户名重复、自我禁用或自我降权、已取消订单登记收款、退款超过净收款、收款/退款流水号重复、已有财务记录的订单删除 |

前端应统一拦截 `401` 并跳转登录页；其他错误根据 `message` 展示。

## 5. V2.0 目标接口规划

下表为客户中心目标接口规划。客户与地址基础接口已在第 2.5 节实现，库存基础接口已在第 2.6 节实现，财务收退款与应收基础接口已在第 2.7 节实现，其余接口仍未实现。

### 5.1 客户与地址

| 方法 | 路径 | 说明 |
| --- | --- | --- |
| GET | `/customers` | 客户分页查询 |
| POST | `/customers` | 新增客户 |
| GET | `/customers/{id}` | 客户详情 |
| PUT | `/customers/{id}` | 修改客户 |
| PATCH | `/customers/{id}/owner` | 分配或转移客户负责人 |
| GET | `/customers/{id}/addresses` | 查询客户地址 |
| POST | `/customers/{id}/addresses` | 新增客户地址 |
| PUT | `/customers/{id}/addresses/{addressId}` | 修改客户地址 |
| PATCH | `/customers/{id}/addresses/{addressId}/default` | 设置默认地址 |

### 5.2 商品与库存

| 方法 | 路径 | 说明 |
| --- | --- | --- |
| GET | `/products` | 查询可售商品 |
| GET | `/admin/products` | 管理员商品分页查询 |
| POST | `/admin/products` | 新增商品 |
| PUT | `/admin/products/{id}` | 修改商品 |
| PATCH | `/admin/products/{id}/status` | 上架、下架或停用商品 |
| GET | `/inventory` | 库存分页查询 |
| POST | `/inventory/inbound` | 入库 |
| POST | `/inventory/adjustments` | 库存调整 |
| GET | `/inventory/flows` | 库存流水查询 |

### 5.3 订单

| 方法 | 路径 | 说明 |
| --- | --- | --- |
| GET | `/orders` | 订单分页查询 |
| POST | `/orders` | 创建订单，包含客户、地址、明细、优惠 |
| GET | `/orders/{id}` | 订单详情和追溯摘要 |
| PUT | `/orders/{id}` | 修改待确认订单核心信息 |
| POST | `/orders/{id}/submit-approval` | 提交审批 |
| POST | `/orders/{id}/confirm` | 确认订单并占用库存 |
| POST | `/orders/{id}/cancel` | 取消订单并释放库存 |
| POST | `/orders/{id}/complete` | 标记业务完成 |
| POST | `/orders/{id}/close` | 关闭订单 |

### 5.4 审批

| 方法 | 路径 | 说明 |
| --- | --- | --- |
| GET | `/approvals` | 审批列表 |
| GET | `/approvals/{id}` | 审批详情 |
| POST | `/approvals/{id}/approve` | 审批通过 |
| POST | `/approvals/{id}/reject` | 审批拒绝 |
| GET | `/approval-configs` | 审批配置 |
| PUT | `/approval-configs/{type}` | 修改审批配置 |

### 5.5 财务

| 方法 | 路径 | 说明 |
| --- | --- | --- |
| POST | `/orders/{id}/payments` | 登记收款 |
| GET | `/orders/{id}/payments` | 查询订单收款记录 |
| POST | `/orders/{id}/refunds` | 登记退款 |
| GET | `/orders/{id}/refunds` | 查询订单退款记录 |
| GET | `/receivables` | 应收款查询 |
| POST | `/orders/{id}/amount-adjustments` | 申请售后金额调整，规划中 |

### 5.6 出库、交付与售后

| 方法 | 路径 | 说明 |
| --- | --- | --- |
| GET | `/shipments/todo` | 待出库列表 |
| POST | `/orders/{id}/shipments` | 创建出库记录 |
| PATCH | `/shipments/{id}/delivery-status` | 更新交付状态 |
| POST | `/orders/{id}/returns` | 创建退货单 |
| GET | `/returns` | 退货单列表 |
| POST | `/returns/{id}/inbound` | 退货入库 |

### 5.7 日志与报表

| 方法 | 路径 | 说明 |
| --- | --- | --- |
| GET | `/operation-logs` | 操作日志查询 |
| GET | `/orders/{id}/trace` | 订单全链路追溯 |
| GET | `/reports/customer-orders` | 客户订单统计 |
| GET | `/reports/receivables` | 客户欠款统计 |
| GET | `/reports/product-sales` | 商品销售统计 |
| GET | `/reports/inventory` | 库存统计 |
| GET | `/reports/payments` | 收款统计 |
| GET | `/reports/refunds` | 退款统计 |
| GET | `/reports/profit` | 利润统计 |

## 6. V2.0 接口设计原则

- 所有金额、折扣、库存和状态变化由后端计算和校验。
- 成本价、利润等敏感字段在后端按权限返回或脱敏。
- 所有写操作必须记录操作人和操作时间；关键操作写审计日志。
- 订单确认、库存占用、出库扣减、取消释放、退货入库需保证事务一致性。
- 支付、退款、库存流水和审批记录独立保存，不覆盖历史数据。

---

**文档审批**

| 角色 | 签字 | 日期 |
| --- | --- | --- |
| 后端开发 | | |
| 前端开发 | | |
| 测试负责 | | |

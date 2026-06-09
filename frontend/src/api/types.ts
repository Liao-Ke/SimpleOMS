export interface ApiResult<T> {
  code: number
  message: string
  data: T
}

export type UserRole = 'ADMIN' | 'USER'

export interface UserInfo {
  id: number
  username: string
  role: UserRole
}

export interface LoginResponse {
  token: string
  user: UserInfo
}

export type ProductStatus = 'ON_SALE' | 'OFF_SALE' | 'DISABLED'

export interface Product {
  id: number
  productNo?: string
  name: string
  category?: string
  spec?: string
  unit?: string
  price: number
  costPrice?: number | null
  description?: string
  stock: number
  warningStock?: number | null
  discountAllowed?: boolean
  defaultDiscount?: number | null
  status?: ProductStatus
  statusText?: string
  createTime?: string
  updateTime?: string
}

export interface CreateProductRequest {
  productNo?: string
  name: string
  category?: string
  spec?: string
  unit?: string
  price: number
  costPrice?: number
  description?: string
  stock: number
  warningStock?: number
  discountAllowed?: boolean
  defaultDiscount?: number
  status?: ProductStatus
}

export interface UpdateProductRequest {
  productNo?: string
  name?: string
  category?: string
  spec?: string
  unit?: string
  price?: number
  costPrice?: number
  description?: string
  stock?: number
  warningStock?: number
  discountAllowed?: boolean
  defaultDiscount?: number
  status?: ProductStatus
}

export interface UpdateProductStatusRequest {
  status: ProductStatus
}

export type InventoryFlowType =
  | 'INBOUND'
  | 'ADJUSTMENT'
  | 'ORDER_OCCUPY'
  | 'ORDER_OCCUPY_ADJUST'
  | 'ORDER_RELEASE'
  | 'OUTBOUND'
  | 'RETURN_INBOUND'

export interface InventoryRecord {
  id: number
  productId: number
  productNo?: string
  productName: string
  category?: string
  spec?: string
  unit?: string
  warningStock?: number | null
  productStatus: ProductStatus
  productStatusText: string
  actualStock: number
  occupiedStock: number
  availableStock: number
  warning: boolean
  createTime: string
  updateTime?: string
}

export interface InventoryFlowRecord {
  id: number
  flowNo: string
  flowType: InventoryFlowType
  flowTypeText: string
  productId: number
  productNoSnapshot?: string
  productNameSnapshot?: string
  orderId?: number
  orderNoSnapshot?: string
  customerId?: number
  customerNameSnapshot?: string
  operatorUserId?: number
  operatorUsernameSnapshot?: string
  beforeActualStock: number
  changeActualStock: number
  afterActualStock: number
  beforeOccupiedStock: number
  changeOccupiedStock: number
  afterOccupiedStock: number
  beforeAvailableStock: number
  changeAvailableStock: number
  afterAvailableStock: number
  remark?: string
  createTime: string
}

export interface InventoryQueryParams {
  page?: number
  size?: number
  productId?: number
  keyword?: string
  warningOnly?: boolean
}

export interface InventoryFlowQueryParams {
  page?: number
  size?: number
  productId?: number
  flowType?: InventoryFlowType
  orderNo?: string
  startTime?: string
  endTime?: string
}

export interface InventoryInboundPayload {
  productId: number
  quantity: number
  remark?: string
}

export interface InventoryAdjustmentPayload {
  productId: number
  actualStock: number
  remark?: string
}

export interface UserVO {
  id: number
  username: string
  role: UserRole
  enabled: boolean
  createTime: string
  updateTime?: string
}

export interface CreateUserRequest {
  username: string
  password: string
  role?: UserRole
  enabled?: boolean
}

export interface UpdateUserRoleRequest {
  role: UserRole
}

export interface UpdateUserEnabledRequest {
  enabled: boolean
}

export interface ResetPasswordRequest {
  newPassword: string
}

export type CustomerStatus = 'ACTIVE' | 'DISABLED'

export interface CustomerAddress {
  id: number
  customerId: number
  receiverName: string
  receiverPhone: string
  province?: string
  city?: string
  district?: string
  detailAddress: string
  defaultFlag: boolean
  remark?: string
  createTime: string
  updateTime?: string
}

export interface CustomerOwnerLog {
  id: number
  customerId: number
  fromOwnerUserId?: number
  fromOwnerUsername?: string
  toOwnerUserId: number
  toOwnerUsername: string
  operatorUserId: number
  operatorUsername: string
  actionType: 'ASSIGN' | 'TRANSFER' | string
  remark?: string
  createTime: string
}

export interface CustomerRecord {
  id: number
  customerNo: string
  name: string
  contactName: string
  contactPhone: string
  level?: string
  source?: string
  region?: string
  ownerUserId: number
  ownerUsername: string
  status: CustomerStatus
  statusText: string
  remark?: string
  createTime: string
  updateTime?: string
}

export interface CustomerDetail extends CustomerRecord {
  addresses: CustomerAddress[]
  ownerLogs: CustomerOwnerLog[]
}

export interface CustomerQueryParams {
  page?: number
  size?: number
  keyword?: string
  ownerUserId?: number
  level?: string
  status?: CustomerStatus
  region?: string
}

export interface CustomerPayload {
  name: string
  contactName: string
  contactPhone: string
  level?: string
  source?: string
  region?: string
  ownerUserId?: number
  status?: CustomerStatus
  remark?: string
}

export interface CustomerOwnerPayload {
  ownerUserId: number
  remark?: string
}

export interface CustomerAddressPayload {
  receiverName: string
  receiverPhone: string
  province?: string
  city?: string
  district?: string
  detailAddress: string
  defaultFlag?: boolean
  remark?: string
}

export type OrderStatus = 0 | 1 | 2
export type ApprovalStatus = 0 | 1 | 2 | 3
export type PaymentStatus = 'UNPAID' | 'PARTIAL' | 'PAID' | 'OVERPAID'

export interface OrderItemRecord {
  id?: number
  productId: number
  productName: string
  productNoSnapshot?: string
  productNameSnapshot?: string
  productSpecSnapshot?: string
  productUnitSnapshot?: string
  unitPrice: number
  costPriceSnapshot?: number | null
  profitAmount?: number | null
  quantity: number
  discount?: number
  originalAmount?: number
  productDiscountAmount?: number
  orderDiscountAmount?: number
  lineAmount: number
  shippedQuantity?: number
  returnedQuantity?: number
  createTime?: string
  updateTime?: string
}

export interface OrderRecord {
  id: number
  orderNo: string
  userId: number
  username: string
  productId: number
  productName: string
  productNoSnapshot?: string
  productNameSnapshot?: string
  productSpecSnapshot?: string
  productUnitSnapshot?: string
  customerId?: number
  customerName?: string
  customerAddressId?: number
  ownerUserId?: number
  ownerUsername?: string
  customerNameSnapshot?: string
  customerContactNameSnapshot?: string
  customerContactPhoneSnapshot?: string
  addressSnapshot?: string
  unitPrice: number
  costPriceSnapshot?: number | null
  profitAmount?: number | null
  quantity: number
  items?: OrderItemRecord[]
  itemCount?: number
  totalAmount: number
  originalAmount?: number
  productDiscountAmount?: number
  orderDiscountAmount?: number
  concessionAmount?: number
  concessionRate?: number
  receivedAmount?: number
  refundedAmount?: number
  netReceivedAmount?: number
  unpaidAmount?: number
  paymentStatus?: PaymentStatus
  paymentStatusText?: string
  approvalStatus?: ApprovalStatus
  approvalStatusText?: string
  approvalReason?: string
  approvalOperatorUserId?: number
  approvalOperatorUsername?: string
  approvalRemark?: string
  approvalTime?: string
  address?: string
  status: OrderStatus
  statusText: string
  createTime: string
  updateTime: string
}

export interface FinanceSummary {
  receivedAmount: number
  refundedAmount: number
  netReceivedAmount: number
  unpaidAmount: number
  paymentStatus: PaymentStatus
  paymentStatusText: string
}

export interface PaymentRecord {
  id: number
  orderId: number
  orderNoSnapshot: string
  customerId?: number | null
  customerNameSnapshot?: string | null
  amount: number
  paymentMethod: string
  paymentNo?: string | null
  operatorUserId?: number | null
  operatorUsernameSnapshot?: string | null
  remark?: string | null
  createTime: string
}

export interface RefundRecord {
  id: number
  orderId: number
  orderNoSnapshot: string
  customerId?: number | null
  customerNameSnapshot?: string | null
  amount: number
  refundMethod: string
  refundNo?: string | null
  reason?: string | null
  operatorUserId?: number | null
  operatorUsernameSnapshot?: string | null
  remark?: string | null
  createTime: string
}

export interface ReceivableRecord {
  orderId: number
  orderNo: string
  userId: number
  username: string
  customerId?: number | null
  customerNameSnapshot?: string | null
  orderStatus: OrderStatus
  orderStatusText: string
  receivableAmount: number
  receivedAmount: number
  refundedAmount: number
  netReceivedAmount: number
  unpaidAmount: number
  paymentStatus: PaymentStatus
  paymentStatusText: string
  orderCreateTime: string
  orderUpdateTime: string
}

export interface PageResult<T> {
  records: T[]
  total: number
  size: number
  current: number
  pages: number
}

export interface OrderQueryParams {
  page?: number
  size?: number
  productName?: string
  status?: OrderStatus
  startTime?: string
  endTime?: string
  userId?: number
  username?: string
}

export interface OrderCreatePayload {
  productId?: number
  customerId?: number
  customerAddressId?: number
  quantity?: number
  items?: OrderItemPayload[]
  orderDiscountAmount?: number
  address?: string
}

export interface OrderUpdatePayload {
  customerId?: number
  customerAddressId?: number
  quantity?: number
  items?: OrderItemPayload[]
  orderDiscountAmount?: number
  address?: string
}

export interface OrderItemPayload {
  productId: number
  quantity: number
  discount?: number
}

export interface OrderStatusPayload {
  status: 1 | 2
}

export interface OrderApprovalPayload {
  action: 'APPROVE' | 'REJECT'
  remark?: string
}

export interface PaymentCreatePayload {
  amount: number
  paymentMethod: string
  paymentNo?: string
  remark?: string
}

export interface RefundCreatePayload {
  amount: number
  refundMethod: string
  refundNo?: string
  reason?: string
  remark?: string
}

export interface ReceivableQueryParams {
  page?: number
  size?: number
  customerId?: number
  keyword?: string
}

export class ApiBusinessError extends Error {
  code: number

  constructor(code: number, message: string) {
    super(message)
    this.name = 'ApiBusinessError'
    this.code = code
  }
}

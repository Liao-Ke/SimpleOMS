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

export interface Product {
  id: number
  name: string
  price: number
  description?: string
  stock: number
  createTime?: string
  updateTime?: string
}

export interface CreateProductRequest {
  name: string
  price: number
  description?: string
  stock: number
}

export interface UpdateProductRequest {
  name?: string
  price?: number
  description?: string
  stock?: number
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

export type OrderStatus = 0 | 1 | 2

export interface OrderRecord {
  id: number
  orderNo: string
  userId: number
  username: string
  productId: number
  productName: string
  unitPrice: number
  quantity: number
  totalAmount: number
  address?: string
  status: OrderStatus
  statusText: string
  createTime: string
  updateTime: string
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
  productId: number
  quantity: number
  address?: string
}

export interface OrderUpdatePayload {
  quantity: number
  address?: string
}

export interface OrderStatusPayload {
  status: 1 | 2
}

export class ApiBusinessError extends Error {
  code: number

  constructor(code: number, message: string) {
    super(message)
    this.name = 'ApiBusinessError'
    this.code = code
  }
}

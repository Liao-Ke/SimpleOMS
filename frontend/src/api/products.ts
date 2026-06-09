import { request, unwrap } from './client'
import type {
  ApiResult,
  CreateProductRequest,
  PageResult,
  Product,
  ProductStatus,
  UpdateProductRequest,
  UpdateProductStatusRequest,
} from './types'

export function listProductsApi() {
  return unwrap(request<ApiResult<Product[]>>('/products'))
}

export function listAdminProductsApi(params: {
  page?: number
  size?: number
  keyword?: string
  status?: ProductStatus
}) {
  return unwrap(
    request<ApiResult<PageResult<Product>>>('/admin/products', {
      query: params,
    })
  )
}

export function createProduct(payload: CreateProductRequest) {
  return unwrap(
    request<ApiResult<Product>>('/admin/products', {
      method: 'POST',
      body: payload,
    })
  )
}

export function updateProduct(id: number, payload: UpdateProductRequest) {
  return unwrap(
    request<ApiResult<Product>>(`/admin/products/${id}`, {
      method: 'PUT',
      body: payload,
    })
  )
}

export function deleteProduct(id: number) {
  return unwrap(
    request<ApiResult<null>>(`/admin/products/${id}`, {
      method: 'DELETE',
    })
  )
}

export function updateProductStatus(id: number, payload: UpdateProductStatusRequest) {
  return unwrap(
    request<ApiResult<Product>>(`/admin/products/${id}/status`, {
      method: 'PATCH',
      body: payload,
    })
  )
}

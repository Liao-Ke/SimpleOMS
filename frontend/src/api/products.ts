import { request, unwrap } from './client'
import type { ApiResult, Product } from './types'

export function listProductsApi() {
  return unwrap(request<ApiResult<Product[]>>('/products'))
}

import { request, unwrap } from './client'
import type {
  ApiResult,
  OrderApprovalPayload,
  OrderCreatePayload,
  OrderQueryParams,
  OrderRecord,
  OrderStatusPayload,
  OrderUpdatePayload,
  PageResult,
} from './types'

export function listOrdersApi(params: OrderQueryParams) {
  return unwrap(
    request<ApiResult<PageResult<OrderRecord>>>('/orders', {
      query: params,
    })
  )
}

export function getOrderApi(id: number) {
  return unwrap(request<ApiResult<OrderRecord>>(`/orders/${id}`))
}

export function createOrderApi(payload: OrderCreatePayload) {
  return unwrap(
    request<ApiResult<{ id: number; orderNo: string }>>('/orders', {
      method: 'POST',
      body: payload,
    })
  )
}

export function updateOrderApi(id: number, payload: OrderUpdatePayload) {
  return unwrap(
    request<ApiResult<null>>(`/orders/${id}`, {
      method: 'PUT',
      body: payload,
    })
  )
}

export function deleteOrderApi(id: number) {
  return unwrap(
    request<ApiResult<null>>(`/orders/${id}`, {
      method: 'DELETE',
    })
  )
}

export function changeOrderStatusApi(id: number, payload: OrderStatusPayload) {
  return unwrap(
    request<ApiResult<null>>(`/orders/${id}/status`, {
      method: 'PATCH',
      body: payload,
    })
  )
}

export function approveOrderApi(id: number, payload: OrderApprovalPayload) {
  return unwrap(
    request<ApiResult<null>>(`/orders/${id}/approval`, {
      method: 'PATCH',
      body: payload,
    })
  )
}

export function getAllOrders(params: OrderQueryParams) {
  return unwrap(
    request<ApiResult<PageResult<OrderRecord>>>('/orders', {
      query: params,
    })
  )
}

import { request, unwrap } from './client'
import type {
  ApiResult,
  InventoryAdjustmentPayload,
  InventoryFlowQueryParams,
  InventoryFlowRecord,
  InventoryInboundPayload,
  InventoryQueryParams,
  InventoryRecord,
  PageResult,
} from './types'

export function listInventory(params: InventoryQueryParams) {
  return unwrap(
    request<ApiResult<PageResult<InventoryRecord>>>('/inventory', {
      query: params,
    })
  )
}

export function inboundInventory(payload: InventoryInboundPayload) {
  return unwrap(
    request<ApiResult<InventoryRecord>>('/inventory/inbound', {
      method: 'POST',
      body: payload,
    })
  )
}

export function adjustInventory(payload: InventoryAdjustmentPayload) {
  return unwrap(
    request<ApiResult<InventoryRecord>>('/inventory/adjustments', {
      method: 'POST',
      body: payload,
    })
  )
}

export function listInventoryFlows(params: InventoryFlowQueryParams) {
  return unwrap(
    request<ApiResult<PageResult<InventoryFlowRecord>>>('/inventory/flows', {
      query: params,
    })
  )
}

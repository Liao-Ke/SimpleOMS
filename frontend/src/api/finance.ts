import { request, unwrap } from './client'
import type {
  ApiResult,
  PaymentCreatePayload,
  PaymentRecord,
  ReceivableQueryParams,
  ReceivableRecord,
  RefundCreatePayload,
  RefundRecord,
  PageResult,
} from './types'

export function createPaymentApi(orderId: number, payload: PaymentCreatePayload) {
  return unwrap(
    request<ApiResult<PaymentRecord>>(`/orders/${orderId}/payments`, {
      method: 'POST',
      body: payload,
    })
  )
}

export function listPaymentsApi(orderId: number) {
  return unwrap(request<ApiResult<PaymentRecord[]>>(`/orders/${orderId}/payments`))
}

export function createRefundApi(orderId: number, payload: RefundCreatePayload) {
  return unwrap(
    request<ApiResult<RefundRecord>>(`/orders/${orderId}/refunds`, {
      method: 'POST',
      body: payload,
    })
  )
}

export function listRefundsApi(orderId: number) {
  return unwrap(request<ApiResult<RefundRecord[]>>(`/orders/${orderId}/refunds`))
}

export function listReceivablesApi(params: ReceivableQueryParams) {
  return unwrap(
    request<ApiResult<PageResult<ReceivableRecord>>>('/receivables', {
      query: params,
    })
  )
}

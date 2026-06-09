import { request, unwrap } from './client'
import type {
  ApiResult,
  CustomerAddress,
  CustomerAddressPayload,
  CustomerDetail,
  CustomerOwnerPayload,
  CustomerPayload,
  CustomerQueryParams,
  CustomerRecord,
  PageResult,
} from './types'

export function listCustomers(params: CustomerQueryParams) {
  return unwrap(
    request<ApiResult<PageResult<CustomerRecord>>>('/customers', {
      query: params,
    })
  )
}

export function getCustomer(id: number) {
  return unwrap(request<ApiResult<CustomerDetail>>(`/customers/${id}`))
}

export function createCustomer(payload: CustomerPayload) {
  return unwrap(
    request<ApiResult<CustomerDetail>>('/customers', {
      method: 'POST',
      body: payload,
    })
  )
}

export function updateCustomer(id: number, payload: CustomerPayload) {
  return unwrap(
    request<ApiResult<CustomerDetail>>(`/customers/${id}`, {
      method: 'PUT',
      body: payload,
    })
  )
}

export function changeCustomerOwner(id: number, payload: CustomerOwnerPayload) {
  return unwrap(
    request<ApiResult<CustomerRecord>>(`/customers/${id}/owner`, {
      method: 'PATCH',
      body: payload,
    })
  )
}

export function listCustomerAddresses(customerId: number) {
  return unwrap(request<ApiResult<CustomerAddress[]>>(`/customers/${customerId}/addresses`))
}

export function createCustomerAddress(customerId: number, payload: CustomerAddressPayload) {
  return unwrap(
    request<ApiResult<CustomerAddress>>(`/customers/${customerId}/addresses`, {
      method: 'POST',
      body: payload,
    })
  )
}

export function updateCustomerAddress(
  customerId: number,
  addressId: number,
  payload: CustomerAddressPayload
) {
  return unwrap(
    request<ApiResult<CustomerAddress>>(`/customers/${customerId}/addresses/${addressId}`, {
      method: 'PUT',
      body: payload,
    })
  )
}

export function setDefaultCustomerAddress(customerId: number, addressId: number) {
  return unwrap(
    request<ApiResult<CustomerAddress>>(`/customers/${customerId}/addresses/${addressId}/default`, {
      method: 'PATCH',
    })
  )
}

import { request, unwrap } from './client'
import type { ApiResult, LoginResponse } from './types'

export function loginApi(payload: { username: string; password: string }) {
  return unwrap(
    request<ApiResult<LoginResponse>>('/auth/login', {
      method: 'POST',
      body: payload,
    })
  )
}

export function logoutApi() {
  return unwrap(
    request<ApiResult<null>>('/auth/logout', {
      method: 'POST',
    })
  )
}

import { request, unwrap } from './client'
import type {
  ApiResult,
  CreateUserRequest,
  PageResult,
  ResetPasswordRequest,
  UpdateUserEnabledRequest,
  UpdateUserRoleRequest,
  UserVO,
} from './types'

export function listUsers(params: {
  page?: number
  size?: number
  username?: string
  role?: string
  enabled?: boolean
}) {
  return unwrap(
    request<ApiResult<PageResult<UserVO>>>('/admin/users', {
      query: params,
    })
  )
}

export function createUser(payload: CreateUserRequest) {
  return unwrap(
    request<ApiResult<UserVO>>('/admin/users', {
      method: 'POST',
      body: payload,
    })
  )
}

export function updateUserRole(id: number, payload: UpdateUserRoleRequest) {
  return unwrap(
    request<ApiResult<null>>(`/admin/users/${id}/role`, {
      method: 'PATCH',
      body: payload,
    })
  )
}

export function updateUserEnabled(id: number, payload: UpdateUserEnabledRequest) {
  return unwrap(
    request<ApiResult<null>>(`/admin/users/${id}/enabled`, {
      method: 'PATCH',
      body: payload,
    })
  )
}

export function resetPassword(id: number, payload: ResetPasswordRequest) {
  return unwrap(
    request<ApiResult<null>>(`/admin/users/${id}/password`, {
      method: 'PATCH',
      body: payload,
    })
  )
}

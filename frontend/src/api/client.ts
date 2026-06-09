import { FetchError, ofetch } from 'ofetch'
import { clearAuth, getToken } from '@/stores/auth'
import { ApiBusinessError, type ApiResult } from './types'

const rawApiBaseUrl = (import.meta.env as { readonly VITE_API_BASE_URL?: unknown })
  .VITE_API_BASE_URL
const API_BASE_URL = typeof rawApiBaseUrl === 'string' && rawApiBaseUrl ? rawApiBaseUrl : '/api'

function redirectToLogin(expired = false) {
  clearAuth()

  if (window.location.pathname !== '/login') {
    if (expired) {
      sessionStorage.setItem('simpleoms_auth_expired', '1')
    }

    window.location.assign('/login')
  }
}

export const request = ofetch.create({
  baseURL: API_BASE_URL,
  onRequest({ options }) {
    const token = getToken()

    if (token) {
      const headers = new Headers(options.headers)

      headers.set('Authorization', `Bearer ${token}`)
      headers.set('satoken', token)
      options.headers = headers
    }
  },
  onResponse({ response }) {
    const body = response._data as ApiResult<unknown> | undefined

    if (body?.code === 401) {
      redirectToLogin(true)
    }

    if (body && typeof body.code === 'number' && body.code !== 200) {
      throw new ApiBusinessError(body.code, body.message || '请求失败')
    }
  },
  onResponseError({ response }) {
    if (response.status === 401) {
      redirectToLogin(true)
    }
  },
})

export async function unwrap<T>(promise: Promise<ApiResult<T>>) {
  try {
    const result = await promise
    return result.data
  } catch (error) {
    if (error instanceof FetchError) {
      const body = error.data as ApiResult<unknown> | undefined
      throw new ApiBusinessError(
        body?.code || error.statusCode || 500,
        body?.message || '服务暂时不可用'
      )
    }

    throw error
  }
}

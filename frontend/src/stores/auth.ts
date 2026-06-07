import type { LoginResponse, UserInfo, UserRole } from '@/api/types'

const TOKEN_KEY = 'simpleoms_token'
const USER_KEY = 'simpleoms_user'

export function getToken() {
  return localStorage.getItem(TOKEN_KEY) || ''
}

export function getUser(): UserInfo | null {
  const raw = localStorage.getItem(USER_KEY)

  if (!raw) {
    return null
  }

  try {
    return JSON.parse(raw) as UserInfo
  } catch {
    localStorage.removeItem(USER_KEY)
    return null
  }
}

export function setAuth(data: LoginResponse) {
  localStorage.setItem(TOKEN_KEY, data.token)
  localStorage.setItem(USER_KEY, JSON.stringify(data.user))
}

export function clearAuth() {
  localStorage.removeItem(TOKEN_KEY)
  localStorage.removeItem(USER_KEY)
}

export function isLoggedIn() {
  return Boolean(getToken())
}

export function isAdmin(): boolean {
  return getUser()?.role === 'ADMIN'
}

export function hasRole(role: UserRole): boolean {
  return getUser()?.role === role
}

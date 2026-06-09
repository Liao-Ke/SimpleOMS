import type { OrderStatus } from '@/api/types'

export const ORDER_STATUS: Record<
  OrderStatus,
  { text: string; tone: 'pending' | 'done' | 'cancelled' }
> = {
  0: { text: '待处理', tone: 'pending' },
  1: { text: '已完成', tone: 'done' },
  2: { text: '已取消', tone: 'cancelled' },
}

export function getStatusText(status: OrderStatus, fallback?: string) {
  return fallback || ORDER_STATUS[status]?.text || '未知状态'
}

export function getStatusTone(status: OrderStatus) {
  return ORDER_STATUS[status]?.tone || 'pending'
}

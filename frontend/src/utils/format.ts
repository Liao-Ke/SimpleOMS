export function formatMoney(value: number | string | null | undefined) {
  const amount = Number(value || 0)

  return new Intl.NumberFormat('zh-CN', {
    style: 'currency',
    currency: 'CNY',
    minimumFractionDigits: 2,
    maximumFractionDigits: 2,
  }).format(amount)
}

export function formatDateRangeValue(value: unknown): [string, string] | [] {
  if (!Array.isArray(value) || value.length !== 2 || !value[0] || !value[1]) {
    return []
  }

  return [String(value[0]), String(value[1])]
}

export function formatDateTime(value: string | null | undefined) {
  if (!value) {
    return ''
  }

  const normalized = value.replace('T', ' ')
  const [datePart, timePart = ''] = normalized.split(' ')
  const compactTime = timePart.split('.')[0]

  if (!datePart || !compactTime) {
    return value
  }

  return `${datePart} ${compactTime}`
}

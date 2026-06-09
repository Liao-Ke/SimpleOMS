<script setup lang="ts">
import { computed } from 'vue'
import type { ApprovalStatus } from '@/api/types'

const props = defineProps<{
  status?: ApprovalStatus | null
  text?: string
}>()

const normalizedStatus = computed(() => props.status ?? 0)

const statusText = computed(() => {
  if (props.text) {
    return props.text
  }
  if (normalizedStatus.value === 1) return '待审批'
  if (normalizedStatus.value === 2) return '已通过'
  if (normalizedStatus.value === 3) return '已拒绝'
  return '无需审批'
})

const statusTone = computed(() => {
  if (normalizedStatus.value === 1) return 'pending'
  if (normalizedStatus.value === 2) return 'approved'
  if (normalizedStatus.value === 3) return 'rejected'
  return 'none'
})
</script>

<template>
  <span class="approval-tag" :class="`approval-tag--${statusTone}`">
    {{ statusText }}
  </span>
</template>

<style scoped>
.approval-tag {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  min-width: 72px;
  height: 26px;
  padding: 0 10px;
  border: 1px solid currentcolor;
  border-radius: var(--oms-radius-sm);
  font-size: 13px;
  font-weight: 600;
  line-height: 1;
  white-space: nowrap;
}

.approval-tag--none {
  color: var(--oms-text-muted);
  background: var(--oms-bg-raised);
}

.approval-tag--pending {
  color: var(--oms-status-pending);
  background: var(--oms-status-pending-bg);
}

.approval-tag--approved {
  color: var(--oms-status-done);
  background: var(--oms-status-done-bg);
}

.approval-tag--rejected {
  color: var(--oms-status-cancelled);
  background: var(--oms-status-cancelled-bg);
}
</style>

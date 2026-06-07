<script setup lang="ts">
import type { OrderStatus } from '@/api/types'
import { getStatusText, getStatusTone } from '@/utils/orderStatus'

const props = defineProps<{
  status: OrderStatus
  text?: string
}>()
</script>

<template>
  <span class="status-tag" :class="`status-tag--${getStatusTone(props.status)}`">
    {{ getStatusText(props.status, props.text) }}
  </span>
</template>

<style scoped>
.status-tag {
  position: relative;
  display: inline-flex;
  align-items: center;
  min-width: 72px;
  height: 26px;
  padding: 0 10px 0 12px;
  border: 1px solid currentcolor;
  border-radius: var(--oms-radius-sm);
  font-size: 13px;
  font-weight: 600;
  line-height: 1;
}

.status-tag::before {
  position: absolute;
  top: 4px;
  bottom: 4px;
  left: 4px;
  width: 3px;
  content: "";
  background: currentcolor;
  border-radius: 2px;
}

.status-tag--pending {
  color: var(--oms-status-pending);
  background: var(--oms-status-pending-bg);
}

.status-tag--done {
  color: var(--oms-status-done);
  background: var(--oms-status-done-bg);
}

.status-tag--cancelled {
  color: var(--oms-status-cancelled);
  background: var(--oms-status-cancelled-bg);
}
</style>

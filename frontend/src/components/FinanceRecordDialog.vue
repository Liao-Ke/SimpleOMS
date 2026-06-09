<script setup lang="ts">
import { computed, reactive, watch } from 'vue'
import type { OrderRecord, PaymentCreatePayload, RefundCreatePayload } from '@/api/types'
import { formatMoney } from '@/utils/format'

type FinanceRecordMode = 'payment' | 'refund'
type FinanceRecordPayload = PaymentCreatePayload | RefundCreatePayload

const props = defineProps<{
  visible: boolean
  mode: FinanceRecordMode
  order: OrderRecord | null
  submitting?: boolean
}>()

const emit = defineEmits<{
  'update:visible': [visible: boolean]
  submit: [payload: FinanceRecordPayload]
}>()

const paymentMethodOptions = ['现金', '银行转账', '微信', '支付宝', '对公账户', '其他'].map(
  (value) => ({
    label: value,
    value,
  })
)

const form = reactive({
  amount: 0,
  method: '银行转账',
  recordNo: '',
  reason: '',
  remark: '',
})

const error = reactive({
  amount: '',
  method: '',
})

const dialogVisible = computed({
  get: () => props.visible,
  set: (value: boolean) => emit('update:visible', value),
})

const isRefund = computed(() => props.mode === 'refund')
const dialogTitle = computed(() => (isRefund.value ? '退款登记' : '收款登记'))
const amountLabel = computed(() => (isRefund.value ? '退款金额' : '收款金额'))
const methodLabel = computed(() => (isRefund.value ? '退款方式' : '收款方式'))
const recordNoLabel = computed(() => (isRefund.value ? '退款流水号' : '收款流水号'))
const recordNoPlaceholder = computed(() =>
  isRefund.value ? '输入退款渠道流水号' : '输入收款渠道流水号'
)
const amountHelpText = computed(() => {
  if (!props.order) return ''
  if (isRefund.value) return `当前可退 ${formatMoney(props.order.netReceivedAmount ?? 0)}`
  return `当前未收 ${formatMoney(props.order.unpaidAmount ?? 0)}`
})
const refundMaxAmount = computed(() => Number(props.order?.netReceivedAmount ?? 0))

function roundMoney(value: number) {
  return Math.round(value * 100) / 100
}

function resetForm() {
  const order = props.order
  const sourceAmount = isRefund.value
    ? Number(order?.netReceivedAmount ?? 0)
    : Number(order?.unpaidAmount ?? order?.totalAmount ?? 0)
  const amount = sourceAmount > 0 ? sourceAmount : 0.01

  form.amount = roundMoney(Math.max(amount, 0))
  form.method = '银行转账'
  form.recordNo = ''
  form.reason = ''
  form.remark = ''
  error.amount = ''
  error.method = ''
}

function trimToUndefined(value: string) {
  const trimmed = value.trim()
  return trimmed || undefined
}

function validateForm() {
  error.amount = ''
  error.method = ''

  let valid = true
  const amount = Number(form.amount)
  const method = form.method.trim()

  if (!Number.isFinite(amount) || amount <= 0) {
    error.amount = `${amountLabel.value}必须大于 0`
    valid = false
  } else if (isRefund.value && amount > refundMaxAmount.value) {
    error.amount = '退款金额不能超过当前净收款金额'
    valid = false
  }

  if (!method) {
    error.method = `${methodLabel.value}不能为空`
    valid = false
  }

  return valid
}

function submitForm() {
  if (!validateForm()) return

  const amount = roundMoney(Number(form.amount))
  const method = form.method.trim()
  const recordNo = trimToUndefined(form.recordNo)
  const remark = trimToUndefined(form.remark)

  if (isRefund.value) {
    emit('submit', {
      amount,
      refundMethod: method,
      refundNo: recordNo,
      reason: trimToUndefined(form.reason),
      remark,
    })
    return
  }

  emit('submit', {
    amount,
    paymentMethod: method,
    paymentNo: recordNo,
    remark,
  })
}

watch(
  () => [
    props.visible,
    props.mode,
    props.order?.id,
    props.order?.unpaidAmount,
    props.order?.netReceivedAmount,
  ],
  () => {
    if (props.visible) {
      resetForm()
    }
  },
  { immediate: true }
)
</script>

<template>
  <t-dialog
    v-model:visible="dialogVisible"
    attach="body"
    :header="dialogTitle"
    width="520px"
    :footer="false"
    destroy-on-close
    :close-on-overlay-click="!props.submitting"
  >
    <form class="finance-form" @submit.prevent="submitForm">
      <div v-if="props.order" class="finance-summary">
        <div>
          <span class="summary-label">订单编号</span>
          <strong class="number-text">{{ props.order.orderNo }}</strong>
        </div>
        <div>
          <span class="summary-label">应收金额</span>
          <strong class="money-text">{{ formatMoney(props.order.totalAmount) }}</strong>
        </div>
        <div>
          <span class="summary-label">净收款</span>
          <strong class="money-text">{{ formatMoney(props.order.netReceivedAmount ?? 0) }}</strong>
        </div>
        <div>
          <span class="summary-label">未收金额</span>
          <strong class="money-text">{{ formatMoney(props.order.unpaidAmount ?? 0) }}</strong>
        </div>
      </div>

      <div class="form-field">
        <label class="field-label" for="finance-amount">{{ amountLabel }}</label>
        <t-input-number
          id="finance-amount"
          v-model="form.amount"
          :min="0.01"
          :max="isRefund ? refundMaxAmount : undefined"
          :decimal-places="2"
          theme="row"
          align="right"
        />
        <p class="field-help" :class="{ 'field-error': error.amount }">
          {{ error.amount || amountHelpText }}
        </p>
      </div>

      <div class="form-field">
        <label class="field-label" for="finance-method">{{ methodLabel }}</label>
        <t-select
          id="finance-method"
          v-model="form.method"
          filterable
          allow-input
          :options="paymentMethodOptions"
          placeholder="选择或输入方式"
        />
        <p v-if="error.method" class="field-error">{{ error.method }}</p>
      </div>

      <div class="form-field">
        <label class="field-label" for="finance-record-no">{{ recordNoLabel }}</label>
        <t-input
          id="finance-record-no"
          v-model="form.recordNo"
          clearable
          :maxlength="64"
          :placeholder="recordNoPlaceholder"
        />
      </div>

      <div v-if="isRefund" class="form-field">
        <label class="field-label" for="finance-reason">退款原因</label>
        <t-input
          id="finance-reason"
          v-model="form.reason"
          clearable
          :maxlength="255"
          placeholder="填写退款原因"
        />
      </div>

      <div class="form-field">
        <label class="field-label" for="finance-remark">备注</label>
        <t-textarea
          id="finance-remark"
          v-model="form.remark"
          :maxlength="500"
          show-limit-number
          :autosize="{ minRows: 3, maxRows: 4 }"
          placeholder="填写对账说明、收款来源或退款补充信息"
        />
      </div>

      <div class="dialog-actions">
        <t-button variant="outline" :disabled="props.submitting" @click="dialogVisible = false"
          >取消</t-button
        >
        <t-button theme="primary" type="submit" :loading="props.submitting">
          {{ isRefund ? '保存退款' : '保存收款' }}
        </t-button>
      </div>
    </form>
  </t-dialog>
</template>

<style scoped>
.finance-form {
  display: grid;
  gap: 16px;
}

.finance-summary {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 10px;
  padding: 12px;
  background: var(--oms-bg-raised);
  border: 1px solid var(--oms-border-soft);
  border-left: 3px solid var(--oms-brand);
  border-radius: var(--oms-radius-md);
}

.finance-summary div,
.form-field {
  display: grid;
  gap: 6px;
  min-width: 0;
}

.summary-label,
.field-label {
  color: var(--oms-text-secondary);
  font-size: 13px;
  font-weight: 600;
}

.finance-summary strong {
  min-width: 0;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.field-help,
.field-error {
  min-height: 18px;
  margin: 0;
  font-size: 12px;
}

.field-help {
  color: var(--oms-text-muted);
}

.field-error {
  color: var(--oms-danger);
}

.dialog-actions {
  display: flex;
  justify-content: flex-end;
  gap: 10px;
  padding-top: 4px;
}

@media (max-width: 520px) {
  .finance-summary {
    grid-template-columns: 1fr;
  }

  .dialog-actions {
    flex-direction: column-reverse;
  }

  .dialog-actions :deep(.t-button) {
    width: 100%;
  }
}
</style>

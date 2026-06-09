<script setup lang="ts">
import { computed } from 'vue'
import type { OrderItemRecord, OrderRecord } from '@/api/types'
import { formatMoney } from '@/utils/format'
import ApprovalTag from './ApprovalTag.vue'
import StatusTag from './StatusTag.vue'

const props = defineProps<{
  visible: boolean
  order: OrderRecord | null
  loading?: boolean
  showApprovalActions?: boolean
  showFinanceActions?: boolean
}>()

const emit = defineEmits<{
  'update:visible': [visible: boolean]
  edit: [order: OrderRecord]
  delete: [order: OrderRecord]
  complete: [order: OrderRecord]
  cancelOrder: [order: OrderRecord]
  approve: [order: OrderRecord]
  reject: [order: OrderRecord]
  payment: [order: OrderRecord]
  refund: [order: OrderRecord]
}>()

const drawerVisible = computed({
  get: () => props.visible,
  set: (value: boolean) => emit('update:visible', value),
})

const orderItems = computed<OrderItemRecord[]>(() => {
  if (!props.order) {
    return []
  }

  if (props.order.items?.length) {
    return props.order.items
  }

  return [
    {
      productId: props.order.productId,
      productName: props.order.productName,
      productNoSnapshot: props.order.productNoSnapshot,
      productNameSnapshot: props.order.productNameSnapshot,
      productSpecSnapshot: props.order.productSpecSnapshot,
      productUnitSnapshot: props.order.productUnitSnapshot,
      unitPrice: props.order.unitPrice,
      costPriceSnapshot: props.order.costPriceSnapshot,
      profitAmount: props.order.profitAmount,
      quantity: props.order.quantity,
      discount: 1,
      originalAmount: props.order.originalAmount ?? props.order.totalAmount,
      productDiscountAmount: props.order.productDiscountAmount ?? 0,
      orderDiscountAmount: props.order.orderDiscountAmount ?? 0,
      lineAmount: props.order.totalAmount,
      shippedQuantity: 0,
      returnedQuantity: 0,
    },
  ]
})

const canApproveOrder = computed(
  () => props.showApprovalActions && props.order?.status === 0 && props.order.approvalStatus === 1
)
const canDeleteOrder = computed(() => {
  const order = props.order
  if (!order || (order.status !== 0 && order.status !== 2)) {
    return false
  }
  return Number(order.receivedAmount || 0) <= 0 && Number(order.refundedAmount || 0) <= 0
})
const canRecordPayment = computed(
  () => props.showFinanceActions && !!props.order && props.order.status !== 2
)
const canRecordRefund = computed(
  () => props.showFinanceActions && Number(props.order?.netReceivedAmount || 0) > 0
)
const canCompleteOrder = computed(() => {
  if (props.order?.status !== 0) {
    return false
  }
  return props.order.approvalStatus !== 1 && props.order.approvalStatus !== 3
})

function displayItemName(item: OrderItemRecord) {
  return item.productNameSnapshot || item.productName
}

function formatPercent(value?: number | null) {
  return `${(Number(value || 0) * 100).toFixed(2)}%`
}

function paymentStatusTheme(status?: string | null) {
  if (status === 'PAID') return 'success'
  if (status === 'PARTIAL') return 'warning'
  if (status === 'OVERPAID') return 'danger'
  return 'default'
}

function emitWithOrder(
  type: 'edit' | 'delete' | 'complete' | 'cancelOrder' | 'approve' | 'reject' | 'payment' | 'refund'
) {
  if (!props.order) {
    return
  }

  if (type === 'edit') {
    emit('edit', props.order)
  } else if (type === 'delete') {
    emit('delete', props.order)
  } else if (type === 'complete') {
    emit('complete', props.order)
  } else if (type === 'approve') {
    emit('approve', props.order)
  } else if (type === 'reject') {
    emit('reject', props.order)
  } else if (type === 'payment') {
    emit('payment', props.order)
  } else if (type === 'refund') {
    emit('refund', props.order)
  } else {
    emit('cancelOrder', props.order)
  }
}
</script>

<template>
  <t-drawer
    v-model:visible="drawerVisible"
    attach="body"
    header="订单详情"
    size="min(720px, 100vw)"
    :footer="false"
    destroy-on-close
  >
    <t-loading :loading="props.loading" text="加载订单详情">
      <div v-if="props.order" class="detail-body">
        <section class="detail-summary">
          <StatusTag :status="props.order.status" :text="props.order.statusText" />
          <div>
            <p class="detail-label">订单编号</p>
            <p class="detail-order-no number-text">{{ props.order.orderNo }}</p>
          </div>
        </section>

        <section class="detail-section">
          <h3>基础信息</h3>
          <dl>
            <div>
              <dt>创建用户</dt>
              <dd>{{ props.order.username }}</dd>
            </div>
            <div>
              <dt>订单 ID</dt>
              <dd class="number-text">{{ props.order.id }}</dd>
            </div>
            <div v-if="props.order.ownerUsername">
              <dt>订单负责人</dt>
              <dd>{{ props.order.ownerUsername }}</dd>
            </div>
          </dl>
        </section>

        <section
          v-if="props.order.customerNameSnapshot || props.order.customerName"
          class="detail-section"
        >
          <h3>客户快照</h3>
          <dl>
            <div>
              <dt>客户</dt>
              <dd>{{ props.order.customerNameSnapshot || props.order.customerName }}</dd>
            </div>
            <div v-if="props.order.customerContactNameSnapshot">
              <dt>联系人</dt>
              <dd>{{ props.order.customerContactNameSnapshot }}</dd>
            </div>
            <div v-if="props.order.customerContactPhoneSnapshot">
              <dt>联系电话</dt>
              <dd class="number-text">{{ props.order.customerContactPhoneSnapshot }}</dd>
            </div>
          </dl>
        </section>

        <section class="detail-section">
          <h3>商品明细</h3>
          <div class="item-list">
            <article
              v-for="item in orderItems"
              :key="item.id || `${item.productId}-${item.productNoSnapshot}`"
              class="item-card"
            >
              <div class="item-card__head">
                <strong>{{ displayItemName(item) }}</strong>
                <span v-if="item.productNoSnapshot" class="number-text">{{
                  item.productNoSnapshot
                }}</span>
              </div>
              <dl class="item-grid">
                <div>
                  <dt>产品 ID</dt>
                  <dd class="number-text">{{ item.productId }}</dd>
                </div>
                <div v-if="item.productSpecSnapshot">
                  <dt>规格</dt>
                  <dd>{{ item.productSpecSnapshot }}</dd>
                </div>
                <div v-if="item.productUnitSnapshot">
                  <dt>单位</dt>
                  <dd>{{ item.productUnitSnapshot }}</dd>
                </div>
                <div>
                  <dt>单价</dt>
                  <dd class="number-text">{{ formatMoney(item.unitPrice) }}</dd>
                </div>
                <div>
                  <dt>数量</dt>
                  <dd class="number-text">{{ item.quantity }}</dd>
                </div>
                <div>
                  <dt>原价</dt>
                  <dd class="number-text">
                    {{ formatMoney(item.originalAmount ?? item.lineAmount) }}
                  </dd>
                </div>
                <div>
                  <dt>折扣</dt>
                  <dd class="number-text">{{ formatPercent(item.discount ?? 1) }}</dd>
                </div>
                <div>
                  <dt>商品优惠</dt>
                  <dd class="number-text">{{ formatMoney(item.productDiscountAmount ?? 0) }}</dd>
                </div>
                <div>
                  <dt>订单优惠</dt>
                  <dd class="number-text">{{ formatMoney(item.orderDiscountAmount ?? 0) }}</dd>
                </div>
                <div>
                  <dt>最终小计</dt>
                  <dd class="money-text">{{ formatMoney(item.lineAmount) }}</dd>
                </div>
                <div v-if="item.costPriceSnapshot !== null && item.costPriceSnapshot !== undefined">
                  <dt>成本</dt>
                  <dd class="number-text">{{ formatMoney(item.costPriceSnapshot) }}</dd>
                </div>
                <div v-if="item.profitAmount !== null && item.profitAmount !== undefined">
                  <dt>利润</dt>
                  <dd class="number-text">{{ formatMoney(item.profitAmount) }}</dd>
                </div>
                <div>
                  <dt>已出库</dt>
                  <dd class="number-text">{{ item.shippedQuantity || 0 }}</dd>
                </div>
                <div>
                  <dt>已退货</dt>
                  <dd class="number-text">{{ item.returnedQuantity || 0 }}</dd>
                </div>
              </dl>
            </article>
          </div>
        </section>

        <section class="detail-section">
          <h3>金额信息</h3>
          <p class="detail-amount money-text">{{ formatMoney(props.order.totalAmount) }}</p>
          <dl>
            <div>
              <dt>原价金额</dt>
              <dd class="number-text">
                {{ formatMoney(props.order.originalAmount ?? props.order.totalAmount) }}
              </dd>
            </div>
            <div>
              <dt>商品优惠</dt>
              <dd class="number-text">{{ formatMoney(props.order.productDiscountAmount ?? 0) }}</dd>
            </div>
            <div>
              <dt>订单优惠</dt>
              <dd class="number-text">{{ formatMoney(props.order.orderDiscountAmount ?? 0) }}</dd>
            </div>
            <div>
              <dt>总让利</dt>
              <dd class="number-text">{{ formatMoney(props.order.concessionAmount ?? 0) }}</dd>
            </div>
            <div>
              <dt>让利比例</dt>
              <dd class="number-text">{{ formatPercent(props.order.concessionRate ?? 0) }}</dd>
            </div>
          </dl>
          <dl
            v-if="
              props.order.costPriceSnapshot !== null && props.order.costPriceSnapshot !== undefined
            "
          >
            <div>
              <dt>成本快照</dt>
              <dd class="number-text">{{ formatMoney(props.order.costPriceSnapshot) }}</dd>
            </div>
            <div v-if="props.order.profitAmount !== null && props.order.profitAmount !== undefined">
              <dt>利润</dt>
              <dd class="number-text">{{ formatMoney(props.order.profitAmount) }}</dd>
            </div>
          </dl>
        </section>

        <section class="detail-section">
          <h3>财务汇总</h3>
          <div class="finance-status">
            <t-tag :theme="paymentStatusTheme(props.order.paymentStatus)" variant="light">
              {{ props.order.paymentStatusText || '未收款' }}
            </t-tag>
            <span class="number-text"
              >净收款 {{ formatMoney(props.order.netReceivedAmount ?? 0) }}</span
            >
          </div>
          <dl>
            <div>
              <dt>已收款</dt>
              <dd class="money-text">{{ formatMoney(props.order.receivedAmount ?? 0) }}</dd>
            </div>
            <div>
              <dt>已退款</dt>
              <dd class="money-text">{{ formatMoney(props.order.refundedAmount ?? 0) }}</dd>
            </div>
            <div>
              <dt>净收款</dt>
              <dd class="money-text">{{ formatMoney(props.order.netReceivedAmount ?? 0) }}</dd>
            </div>
            <div>
              <dt>未收金额</dt>
              <dd class="money-text">{{ formatMoney(props.order.unpaidAmount ?? 0) }}</dd>
            </div>
          </dl>
        </section>

        <section class="detail-section">
          <h3>优惠审批</h3>
          <dl>
            <div>
              <dt>审批状态</dt>
              <dd>
                <ApprovalTag
                  :status="props.order.approvalStatus"
                  :text="props.order.approvalStatusText"
                />
              </dd>
            </div>
            <div v-if="props.order.approvalReason">
              <dt>触发原因</dt>
              <dd>{{ props.order.approvalReason }}</dd>
            </div>
            <div v-if="props.order.approvalOperatorUsername">
              <dt>处理人</dt>
              <dd>{{ props.order.approvalOperatorUsername }}</dd>
            </div>
            <div v-if="props.order.approvalTime">
              <dt>处理时间</dt>
              <dd class="number-text">{{ props.order.approvalTime }}</dd>
            </div>
            <div v-if="props.order.approvalRemark">
              <dt>审批备注</dt>
              <dd>{{ props.order.approvalRemark }}</dd>
            </div>
          </dl>
        </section>

        <section class="detail-section">
          <h3>收货地址快照</h3>
          <p class="detail-address">
            {{ props.order.addressSnapshot || props.order.address || '未填写' }}
          </p>
        </section>

        <section class="detail-section">
          <h3>时间信息</h3>
          <dl>
            <div>
              <dt>下单时间</dt>
              <dd class="number-text">{{ props.order.createTime }}</dd>
            </div>
            <div>
              <dt>更新时间</dt>
              <dd class="number-text">{{ props.order.updateTime }}</dd>
            </div>
          </dl>
        </section>

        <div class="drawer-actions">
          <template v-if="props.order.status === 0">
            <t-button variant="outline" @click="emitWithOrder('edit')">编辑</t-button>
            <template v-if="canApproveOrder">
              <t-button theme="success" @click="emitWithOrder('approve')">审批通过</t-button>
              <t-button theme="danger" variant="outline" @click="emitWithOrder('reject')"
                >审批拒绝</t-button
              >
            </template>
            <template v-if="canRecordPayment || canRecordRefund">
              <t-button
                v-if="canRecordPayment"
                theme="primary"
                variant="outline"
                @click="emitWithOrder('payment')"
              >
                收款登记
              </t-button>
              <t-button
                v-if="canRecordRefund"
                theme="warning"
                variant="outline"
                @click="emitWithOrder('refund')"
              >
                退款登记
              </t-button>
            </template>
            <t-button v-if="canCompleteOrder" theme="success" @click="emitWithOrder('complete')"
              >标记完成</t-button
            >
            <t-button theme="warning" variant="outline" @click="emitWithOrder('cancelOrder')"
              >取消订单</t-button
            >
            <t-button
              v-if="canDeleteOrder"
              theme="danger"
              variant="outline"
              @click="emitWithOrder('delete')"
              >删除</t-button
            >
          </template>
          <template v-else-if="props.order.status === 2">
            <t-button
              v-if="canRecordRefund"
              theme="warning"
              variant="outline"
              @click="emitWithOrder('refund')"
            >
              退款登记
            </t-button>
            <t-button
              v-if="canDeleteOrder"
              theme="danger"
              variant="outline"
              @click="emitWithOrder('delete')"
              >删除</t-button
            >
            <t-button variant="outline" @click="drawerVisible = false">关闭</t-button>
          </template>
          <template v-else>
            <t-button
              v-if="canRecordPayment || canRecordRefund"
              theme="primary"
              variant="outline"
              @click="emitWithOrder('payment')"
            >
              收款登记
            </t-button>
            <t-button
              v-if="canRecordRefund"
              theme="warning"
              variant="outline"
              @click="emitWithOrder('refund')"
            >
              退款登记
            </t-button>
            <t-button variant="outline" @click="drawerVisible = false">关闭</t-button>
          </template>
        </div>
      </div>
    </t-loading>
  </t-drawer>
</template>

<style scoped>
.detail-body {
  display: grid;
  gap: 18px;
}

.detail-summary {
  display: grid;
  gap: 12px;
  padding: 14px;
  background: var(--oms-bg-raised);
  border: 1px solid var(--oms-border-soft);
  border-left: 3px solid var(--oms-brand);
  border-radius: var(--oms-radius-md);
}

.detail-label {
  margin: 0 0 4px;
  color: var(--oms-text-muted);
  font-size: 13px;
}

.detail-order-no {
  margin: 0;
  font-size: 18px;
  font-weight: 700;
}

.detail-section {
  display: grid;
  gap: 10px;
}

.detail-section h3 {
  margin: 0;
  color: var(--oms-text-primary);
  font-size: 15px;
}

.detail-section dl {
  display: grid;
  gap: 8px;
  margin: 0;
}

.detail-section dl div {
  display: grid;
  grid-template-columns: 112px minmax(0, 1fr);
  gap: 12px;
}

.detail-section dt {
  color: var(--oms-text-muted);
}

.detail-section dd {
  min-width: 0;
  margin: 0;
  color: var(--oms-text-primary);
  overflow-wrap: anywhere;
}

.detail-amount {
  margin: 0;
  font-size: 28px;
}

.finance-status {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 10px;
}

.detail-address {
  margin: 0;
  color: var(--oms-text-secondary);
  line-height: 1.7;
  overflow-wrap: anywhere;
}

.item-list {
  display: grid;
  gap: 10px;
}

.item-card {
  display: grid;
  gap: 10px;
  padding: 12px;
  background: var(--oms-bg-raised);
  border: 1px solid var(--oms-border-soft);
  border-radius: var(--oms-radius-md);
}

.item-card__head {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 12px;
}

.item-card__head strong {
  min-width: 0;
  overflow-wrap: anywhere;
}

.item-card__head span {
  flex: 0 0 auto;
  color: var(--oms-text-muted);
  font-size: 13px;
}

.item-grid {
  display: grid !important;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 8px 14px !important;
}

.item-grid div {
  display: grid !important;
  grid-template-columns: 72px minmax(0, 1fr) !important;
  gap: 8px !important;
}

.drawer-actions {
  display: flex;
  flex-wrap: wrap;
  gap: 10px;
  padding-top: 8px;
  border-top: 1px solid var(--oms-border-soft);
}

@media (max-width: 520px) {
  .detail-section dl div {
    grid-template-columns: 1fr;
    gap: 2px;
  }

  .item-card__head,
  .item-grid {
    grid-template-columns: 1fr;
  }

  .item-card__head {
    display: grid;
  }

  .item-grid div {
    grid-template-columns: 1fr !important;
    gap: 2px !important;
  }
}
</style>

<script setup lang="ts">
import { computed } from 'vue'
import type { OrderRecord } from '@/api/types'
import { formatMoney } from '@/utils/format'
import StatusTag from './StatusTag.vue'

const props = defineProps<{
  visible: boolean
  order: OrderRecord | null
  loading?: boolean
}>()

const emit = defineEmits<{
  'update:visible': [visible: boolean]
  edit: [order: OrderRecord]
  delete: [order: OrderRecord]
  complete: [order: OrderRecord]
  cancelOrder: [order: OrderRecord]
}>()

const drawerVisible = computed({
  get: () => props.visible,
  set: (value: boolean) => emit('update:visible', value),
})

function emitWithOrder(type: 'edit' | 'delete' | 'complete' | 'cancelOrder') {
  if (!props.order) {
    return
  }

  if (type === 'edit') {
    emit('edit', props.order)
  } else if (type === 'delete') {
    emit('delete', props.order)
  } else if (type === 'complete') {
    emit('complete', props.order)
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
    size="480px"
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

        <section v-if="props.order.customerNameSnapshot || props.order.customerName" class="detail-section">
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
          <h3>产品信息</h3>
          <dl>
            <div v-if="props.order.productNoSnapshot">
              <dt>商品编号</dt>
              <dd class="number-text">{{ props.order.productNoSnapshot }}</dd>
            </div>
            <div>
              <dt>商品名称</dt>
              <dd>{{ props.order.productNameSnapshot || props.order.productName }}</dd>
            </div>
            <div>
              <dt>产品 ID</dt>
              <dd class="number-text">{{ props.order.productId }}</dd>
            </div>
            <div v-if="props.order.productSpecSnapshot">
              <dt>规格型号</dt>
              <dd>{{ props.order.productSpecSnapshot }}</dd>
            </div>
            <div v-if="props.order.productUnitSnapshot">
              <dt>单位</dt>
              <dd>{{ props.order.productUnitSnapshot }}</dd>
            </div>
            <div>
              <dt>单价快照</dt>
              <dd class="number-text">{{ formatMoney(props.order.unitPrice) }}</dd>
            </div>
            <div>
              <dt>数量</dt>
              <dd class="number-text">{{ props.order.quantity }}</dd>
            </div>
          </dl>
        </section>

        <section class="detail-section">
          <h3>金额信息</h3>
          <p class="detail-amount money-text">{{ formatMoney(props.order.totalAmount) }}</p>
          <dl v-if="props.order.costPriceSnapshot !== null && props.order.costPriceSnapshot !== undefined">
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
          <h3>收货地址快照</h3>
          <p class="detail-address">{{ props.order.addressSnapshot || props.order.address || '未填写' }}</p>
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
            <t-button theme="success" @click="emitWithOrder('complete')">标记完成</t-button>
            <t-button theme="warning" variant="outline" @click="emitWithOrder('cancelOrder')">取消订单</t-button>
            <t-button theme="danger" variant="outline" @click="emitWithOrder('delete')">删除</t-button>
          </template>
          <template v-else-if="props.order.status === 2">
            <t-button theme="danger" variant="outline" @click="emitWithOrder('delete')">删除</t-button>
            <t-button variant="outline" @click="drawerVisible = false">关闭</t-button>
          </template>
          <t-button v-else variant="outline" @click="drawerVisible = false">关闭</t-button>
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

.detail-address {
  margin: 0;
  color: var(--oms-text-secondary);
  line-height: 1.7;
  overflow-wrap: anywhere;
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
}
</style>

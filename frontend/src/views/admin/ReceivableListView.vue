<script setup lang="ts">
import { computed, onMounted, reactive, ref } from 'vue'
import { MessagePlugin } from 'tdesign-vue-next'
import {
  MoneyIcon,
  RefreshIcon,
  RollbackIcon,
  SearchIcon,
  ViewListIcon,
} from 'tdesign-icons-vue-next'
import { createPaymentApi, createRefundApi, listReceivablesApi } from '@/api/finance'
import type {
  OrderRecord,
  PageResult,
  PaymentCreatePayload,
  ReceivableRecord,
  RefundCreatePayload,
} from '@/api/types'
import FinanceRecordDialog from '@/components/FinanceRecordDialog.vue'
import StatusTag from '@/components/StatusTag.vue'
import { formatDateTime, formatMoney } from '@/utils/format'

type FinanceMode = 'payment' | 'refund'

const filters = reactive({
  keyword: '',
  customerId: '',
})

const page = reactive({
  current: 1,
  pageSize: 10,
})

const listState = reactive<PageResult<ReceivableRecord>>({
  records: [],
  total: 0,
  size: 10,
  current: 1,
  pages: 0,
})

const loading = ref(false)
const initialLoaded = ref(false)
const loadError = ref('')
const lastRefreshAt = ref('')
const financeVisible = ref(false)
const financeMode = ref<FinanceMode>('payment')
const financeSubmitting = ref(false)
const activeReceivable = ref<ReceivableRecord | null>(null)

const receivableRows = computed(() => (Array.isArray(listState.records) ? listState.records : []))
const currentPageSummary = computed(() => {
  return receivableRows.value.reduce(
    (summary, row) => {
      summary.receivable += Number(row.receivableAmount || 0)
      summary.received += Number(row.receivedAmount || 0)
      summary.refunded += Number(row.refundedAmount || 0)
      summary.unpaid += Number(row.unpaidAmount || 0)
      return summary
    },
    { receivable: 0, received: 0, refunded: 0, unpaid: 0 }
  )
})
const financeOrder = computed<OrderRecord | null>(() => {
  if (!activeReceivable.value) {
    return null
  }

  return toOrderRecord(activeReceivable.value)
})

function updateRefreshTime() {
  const now = new Date()
  const pad = (value: number) => String(value).padStart(2, '0')
  lastRefreshAt.value = `${now.getFullYear()}-${pad(now.getMonth() + 1)}-${pad(now.getDate())} ${pad(now.getHours())}:${pad(now.getMinutes())}:${pad(now.getSeconds())}`
}

function resolveCustomerId() {
  const value = filters.customerId.trim()

  if (!value) {
    return undefined
  }

  const parsed = Number(value)
  if (!Number.isInteger(parsed) || parsed <= 0) {
    MessagePlugin.warning('客户 ID 必须为正整数')
    return null
  }

  return parsed
}

async function fetchReceivables(options: { keepPage?: boolean } = {}) {
  if (!options.keepPage) {
    page.current = 1
  }

  const customerId = resolveCustomerId()
  if (customerId === null) {
    return
  }

  loading.value = true
  loadError.value = ''

  try {
    const data = await listReceivablesApi({
      page: page.current,
      size: page.pageSize,
      customerId,
      keyword: filters.keyword.trim() || undefined,
    })

    listState.records = data.records
    listState.total = data.total
    listState.size = data.size
    listState.current = data.current
    listState.pages = data.pages
    page.current = data.current
    page.pageSize = data.size
    initialLoaded.value = true
    updateRefreshTime()
  } catch (error) {
    const message = error instanceof Error ? error.message : '应收列表加载失败'
    loadError.value = message
    MessagePlugin.error(message)
  } finally {
    loading.value = false
  }
}

function resetFilters() {
  filters.keyword = ''
  filters.customerId = ''
  fetchReceivables()
}

function onPageChange(pageInfo: { current: number; pageSize: number }) {
  page.current = pageInfo.current
  page.pageSize = pageInfo.pageSize
  fetchReceivables({ keepPage: true })
}

function toOrderRecord(row: ReceivableRecord): OrderRecord {
  return {
    id: row.orderId,
    orderNo: row.orderNo,
    userId: row.userId,
    username: row.username,
    productId: 0,
    productName: row.customerNameSnapshot || row.orderNo,
    customerId: row.customerId ?? undefined,
    customerNameSnapshot: row.customerNameSnapshot ?? undefined,
    unitPrice: row.receivableAmount,
    quantity: 1,
    totalAmount: row.receivableAmount,
    receivedAmount: row.receivedAmount,
    refundedAmount: row.refundedAmount,
    netReceivedAmount: row.netReceivedAmount,
    unpaidAmount: row.unpaidAmount,
    paymentStatus: row.paymentStatus,
    paymentStatusText: row.paymentStatusText,
    status: row.orderStatus,
    statusText: row.orderStatusText,
    createTime: row.orderCreateTime,
    updateTime: row.orderUpdateTime,
  }
}

function openFinanceDialog(mode: FinanceMode, row: ReceivableRecord) {
  financeMode.value = mode
  activeReceivable.value = row
  financeVisible.value = true
}

async function submitFinanceRecord(payload: PaymentCreatePayload | RefundCreatePayload) {
  const row = activeReceivable.value
  if (!row) {
    return
  }

  financeSubmitting.value = true

  try {
    if (financeMode.value === 'payment') {
      await createPaymentApi(row.orderId, payload as PaymentCreatePayload)
      MessagePlugin.success('收款登记成功')
    } else {
      await createRefundApi(row.orderId, payload as RefundCreatePayload)
      MessagePlugin.success('退款登记成功')
    }

    financeVisible.value = false
    await fetchReceivables({ keepPage: true })
  } catch (error) {
    const message = error instanceof Error ? error.message : '财务登记失败'
    MessagePlugin.error(message)
  } finally {
    financeSubmitting.value = false
  }
}

function canRecordPayment(row: ReceivableRecord) {
  return row.orderStatus !== 2
}

function canRecordRefund(row: ReceivableRecord) {
  return Number(row.netReceivedAmount || 0) > 0
}

function paymentStatusTheme(status?: string | null) {
  if (status === 'PAID') return 'success'
  if (status === 'PARTIAL') return 'warning'
  if (status === 'OVERPAID') return 'danger'
  return 'default'
}

onMounted(() => {
  fetchReceivables({ keepPage: true })
})
</script>

<template>
  <section class="receivable-page">
    <div class="page-toolbar">
      <div>
        <h1>应收管理</h1>
        <p>查看订单应收、净收款和未收金额，登记收款与退款。</p>
      </div>

      <div class="toolbar-actions">
        <t-button
          variant="outline"
          :loading="loading"
          @click="fetchReceivables({ keepPage: true })"
        >
          <template #icon>
            <RefreshIcon />
          </template>
          刷新
        </t-button>
      </div>
    </div>

    <div class="workspace">
      <form class="filter-bar" @submit.prevent="fetchReceivables()">
        <label class="filter-field" for="receivable-keyword">
          <span>关键词</span>
          <t-input
            id="receivable-keyword"
            v-model="filters.keyword"
            clearable
            placeholder="订单号、客户、商品、用户名"
            @enter="fetchReceivables()"
          >
            <template #prefixIcon>
              <SearchIcon />
            </template>
          </t-input>
        </label>

        <label class="filter-field" for="receivable-customer-id">
          <span>客户 ID</span>
          <t-input
            id="receivable-customer-id"
            v-model="filters.customerId"
            clearable
            placeholder="请输入客户 ID"
            @enter="fetchReceivables()"
          />
        </label>

        <div class="filter-actions">
          <t-button theme="primary" type="submit" :loading="loading">查询</t-button>
          <t-button variant="outline" @click="resetFilters">重置</t-button>
        </div>
      </form>

      <div class="metric-row">
        <div class="metric-item">
          <span>当前页应收</span>
          <strong class="money-text">{{ formatMoney(currentPageSummary.receivable) }}</strong>
        </div>
        <div class="metric-item">
          <span>当前页已收</span>
          <strong class="money-text">{{ formatMoney(currentPageSummary.received) }}</strong>
        </div>
        <div class="metric-item">
          <span>当前页已退</span>
          <strong class="money-text">{{ formatMoney(currentPageSummary.refunded) }}</strong>
        </div>
        <div class="metric-item metric-item--warning">
          <span>当前页未收</span>
          <strong class="money-text">{{ formatMoney(currentPageSummary.unpaid) }}</strong>
        </div>
      </div>

      <div class="list-summary">
        <div>
          <strong class="number-text">共 {{ listState.total }} 条</strong>
          <span>每页 {{ page.pageSize }} 条</span>
          <span v-if="lastRefreshAt">最近刷新：{{ lastRefreshAt }}</span>
        </div>
        <span class="summary-status" :class="{ 'summary-status--loading': loading }">
          {{ loading ? '查询中' : loadError ? '请求失败' : '列表就绪' }}
        </span>
      </div>

      <div class="table-region" :class="{ 'table-region--loading': loading && initialLoaded }">
        <div v-if="!initialLoaded && loading" class="table-skeleton">
          <t-skeleton v-for="item in 6" :key="item" theme="paragraph" />
        </div>

        <div v-else-if="loadError" class="empty-state">
          <ViewListIcon class="empty-icon" />
          <strong>应收列表加载失败</strong>
          <p>{{ loadError }}</p>
          <t-button theme="primary" @click="fetchReceivables({ keepPage: true })"
            >重新加载</t-button
          >
        </div>

        <div v-else-if="!receivableRows.length" class="empty-state">
          <ViewListIcon class="empty-icon" />
          <strong>暂无应收记录</strong>
          <p>当前筛选条件下没有订单应收数据。</p>
        </div>

        <template v-else>
          <div class="desktop-table-wrap">
            <table class="receivable-table">
              <thead>
                <tr>
                  <th>订单编号</th>
                  <th>客户/用户</th>
                  <th class="align-right">应收金额</th>
                  <th class="align-right">已收/已退</th>
                  <th class="align-right">净收/未收</th>
                  <th>回款状态</th>
                  <th>订单状态</th>
                  <th>更新时间</th>
                  <th class="align-right action-head">操作</th>
                </tr>
              </thead>
              <tbody>
                <tr v-for="row in receivableRows" :key="row.orderId">
                  <td class="number-text order-no" :title="row.orderNo">{{ row.orderNo }}</td>
                  <td>
                    <div class="cell-main">
                      <strong>{{ row.customerNameSnapshot || '未绑定客户' }}</strong>
                      <span>{{ row.username }}</span>
                    </div>
                  </td>
                  <td class="money-text align-right">{{ formatMoney(row.receivableAmount) }}</td>
                  <td class="align-right">
                    <div class="money-stack">
                      <span class="money-text">{{ formatMoney(row.receivedAmount) }}</span>
                      <small>{{ formatMoney(row.refundedAmount) }}</small>
                    </div>
                  </td>
                  <td class="align-right">
                    <div class="money-stack">
                      <span class="money-text">{{ formatMoney(row.netReceivedAmount) }}</span>
                      <small>{{ formatMoney(row.unpaidAmount) }}</small>
                    </div>
                  </td>
                  <td>
                    <t-tag
                      size="small"
                      :theme="paymentStatusTheme(row.paymentStatus)"
                      variant="light"
                    >
                      {{ row.paymentStatusText }}
                    </t-tag>
                  </td>
                  <td>
                    <StatusTag :status="row.orderStatus" :text="row.orderStatusText" />
                  </td>
                  <td class="number-text time-cell">{{ formatDateTime(row.orderUpdateTime) }}</td>
                  <td class="row-actions">
                    <t-button
                      v-if="canRecordPayment(row)"
                      theme="primary"
                      variant="text"
                      size="small"
                      @click="openFinanceDialog('payment', row)"
                    >
                      <template #icon>
                        <MoneyIcon />
                      </template>
                      收款
                    </t-button>
                    <t-button
                      v-if="canRecordRefund(row)"
                      theme="warning"
                      variant="text"
                      size="small"
                      @click="openFinanceDialog('refund', row)"
                    >
                      <template #icon>
                        <RollbackIcon />
                      </template>
                      退款
                    </t-button>
                  </td>
                </tr>
              </tbody>
            </table>
          </div>

          <div class="mobile-list">
            <article v-for="row in receivableRows" :key="row.orderId" class="mobile-receivable">
              <div class="mobile-receivable__head">
                <span class="number-text">{{ row.orderNo }}</span>
                <StatusTag :status="row.orderStatus" :text="row.orderStatusText" />
              </div>
              <strong>{{ row.customerNameSnapshot || '未绑定客户' }}</strong>
              <span class="mobile-receivable__user">用户：{{ row.username }}</span>
              <div class="mobile-receivable__amounts">
                <span
                  >应收 <b class="money-text">{{ formatMoney(row.receivableAmount) }}</b></span
                >
                <span
                  >未收 <b class="money-text">{{ formatMoney(row.unpaidAmount) }}</b></span
                >
              </div>
              <div class="mobile-receivable__meta">
                <t-tag size="small" :theme="paymentStatusTheme(row.paymentStatus)" variant="light">
                  {{ row.paymentStatusText }}
                </t-tag>
                <span class="number-text">{{ formatDateTime(row.orderUpdateTime) }}</span>
              </div>
              <div class="mobile-receivable__actions">
                <t-button
                  v-if="canRecordPayment(row)"
                  theme="primary"
                  variant="text"
                  size="small"
                  @click="openFinanceDialog('payment', row)"
                  >收款</t-button
                >
                <t-button
                  v-if="canRecordRefund(row)"
                  theme="warning"
                  variant="text"
                  size="small"
                  @click="openFinanceDialog('refund', row)"
                  >退款</t-button
                >
              </div>
            </article>
          </div>
        </template>
      </div>

      <div class="pagination-row" v-if="listState.total > 0">
        <t-pagination
          :current="page.current"
          :page-size="page.pageSize"
          :total="listState.total"
          :page-size-options="[10, 20, 50]"
          show-jumper
          @change="onPageChange"
        />
      </div>
    </div>

    <FinanceRecordDialog
      v-model:visible="financeVisible"
      :mode="financeMode"
      :order="financeOrder"
      :submitting="financeSubmitting"
      @submit="submitFinanceRecord"
    />
  </section>
</template>

<style scoped>
.receivable-page {
  display: grid;
  grid-template-rows: auto minmax(0, 1fr);
  gap: 16px;
  min-height: 100%;
  animation: page-in 160ms ease-out both;
}

@keyframes page-in {
  from {
    opacity: 0;
    transform: translateY(6px);
  }
  to {
    opacity: 1;
    transform: translateY(0);
  }
}

.page-toolbar {
  display: flex;
  align-items: flex-end;
  justify-content: space-between;
  gap: 16px;
}

.page-toolbar h1,
.page-toolbar p {
  margin: 0;
}

.page-toolbar h1 {
  font-size: 24px;
}

.page-toolbar p {
  margin-top: 6px;
  color: var(--oms-text-secondary);
}

.toolbar-actions,
.filter-actions,
.row-actions,
.mobile-receivable__actions {
  display: flex;
  align-items: center;
  gap: 8px;
}

.workspace {
  display: flex;
  flex-direction: column;
  min-height: 0;
  overflow: hidden;
  background: var(--oms-bg-surface);
  border: 1px solid var(--oms-border-soft);
  border-radius: var(--oms-radius-md);
  box-shadow: var(--oms-shadow-surface);
}

.filter-bar {
  display: grid;
  grid-template-columns: minmax(260px, 1fr) minmax(160px, 0.4fr) auto;
  gap: 12px;
  align-items: end;
  padding: 16px;
  background: var(--oms-bg-raised);
  border-bottom: 1px solid var(--oms-border-soft);
}

.filter-field {
  display: grid;
  gap: 8px;
  min-width: 0;
}

.filter-field span {
  color: var(--oms-text-secondary);
  font-size: 13px;
  font-weight: 600;
}

.filter-actions {
  justify-content: flex-end;
}

.metric-row {
  display: grid;
  grid-template-columns: repeat(4, minmax(0, 1fr));
  gap: 1px;
  background: var(--oms-border-soft);
  border-bottom: 1px solid var(--oms-border-soft);
}

.metric-item {
  display: grid;
  gap: 6px;
  min-width: 0;
  padding: 14px 16px;
  background: var(--oms-bg-surface);
}

.metric-item span {
  color: var(--oms-text-muted);
  font-size: 12px;
}

.metric-item strong {
  min-width: 0;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
  font-size: 22px;
  line-height: 1;
}

.metric-item--warning strong {
  color: var(--oms-status-pending);
}

.list-summary {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  min-height: 48px;
  padding: 0 16px;
  color: var(--oms-text-secondary);
  border-bottom: 1px solid var(--oms-border-soft);
}

.list-summary div {
  display: flex;
  flex-wrap: wrap;
  gap: 12px;
}

.summary-status {
  display: inline-flex;
  align-items: center;
  height: 24px;
  padding: 0 8px;
  color: var(--oms-brand);
  background: var(--oms-brand-soft);
  border: 1px solid rgba(15, 91, 73, 0.16);
  border-radius: var(--oms-radius-sm);
  font-size: 12px;
  font-weight: 700;
}

.summary-status--loading {
  color: var(--oms-status-pending);
  background: var(--oms-status-pending-bg);
  border-color: rgba(184, 115, 24, 0.22);
}

.table-region {
  flex: 1;
  min-height: 430px;
  transition: opacity 160ms ease;
}

.table-region--loading {
  opacity: 0.66;
}

.table-skeleton {
  display: grid;
  gap: 18px;
  padding: 20px;
}

.desktop-table-wrap {
  min-height: 100%;
  overflow-x: auto;
}

.receivable-table {
  width: 100%;
  min-width: 1280px;
  border-collapse: collapse;
  table-layout: fixed;
}

.receivable-table th,
.receivable-table td {
  height: 52px;
  padding: 0 12px;
  border-bottom: 1px solid var(--oms-border-soft);
  text-align: left;
  vertical-align: middle;
}

.receivable-table th {
  color: var(--oms-text-muted);
  font-size: 13px;
  font-weight: 700;
  background: #f8faf6;
}

.receivable-table tbody tr:hover {
  background: #fbfcf8;
}

.receivable-table th:nth-child(1),
.receivable-table td:nth-child(1) {
  width: 180px;
}

.receivable-table th:nth-child(2),
.receivable-table td:nth-child(2) {
  width: 220px;
}

.receivable-table th:nth-child(3),
.receivable-table td:nth-child(3),
.receivable-table th:nth-child(4),
.receivable-table td:nth-child(4),
.receivable-table th:nth-child(5),
.receivable-table td:nth-child(5) {
  width: 140px;
}

.receivable-table th:nth-child(6),
.receivable-table td:nth-child(6),
.receivable-table th:nth-child(7),
.receivable-table td:nth-child(7) {
  width: 110px;
}

.receivable-table th:nth-child(8),
.receivable-table td:nth-child(8) {
  width: 168px;
}

.receivable-table th:nth-child(9),
.receivable-table td:nth-child(9) {
  width: 180px;
}

.align-right {
  text-align: right !important;
}

.order-no,
.time-cell {
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.time-cell {
  color: var(--oms-text-secondary);
  font-size: 13px;
}

.cell-main {
  display: grid;
  gap: 4px;
  min-width: 0;
}

.cell-main strong,
.cell-main span {
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.cell-main span {
  color: var(--oms-text-muted);
  font-size: 13px;
}

.money-stack {
  display: grid;
  gap: 4px;
}

.money-stack small {
  color: var(--oms-text-muted);
  font-family: var(--oms-font-number);
  font-variant-numeric: tabular-nums;
}

.row-actions {
  justify-content: flex-end;
  flex-wrap: nowrap;
  white-space: nowrap;
}

.mobile-list {
  display: none;
}

.empty-state {
  display: grid;
  place-items: center;
  align-content: center;
  gap: 10px;
  min-height: 420px;
  padding: 24px;
  text-align: center;
  color: var(--oms-text-secondary);
}

.empty-state strong {
  color: var(--oms-text-primary);
  font-size: 17px;
}

.empty-state p {
  margin: 0;
}

.empty-icon {
  width: 38px;
  height: 38px;
  color: var(--oms-brand);
}

.pagination-row {
  display: flex;
  justify-content: flex-end;
  padding: 14px 16px;
  border-top: 1px solid var(--oms-border-soft);
}

.mobile-receivable__user {
  color: var(--oms-text-muted);
  font-size: 13px;
}

@media (max-width: 900px) {
  .filter-bar,
  .metric-row {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }

  .filter-actions {
    grid-column: span 2;
  }
}

@media (max-width: 720px) {
  .page-toolbar {
    align-items: stretch;
    flex-direction: column;
  }

  .toolbar-actions,
  .filter-actions {
    justify-content: stretch;
  }

  .toolbar-actions > *,
  .filter-actions > * {
    flex: 1;
  }

  .filter-bar,
  .metric-row {
    grid-template-columns: minmax(0, 1fr);
  }

  .filter-actions {
    grid-column: auto;
  }

  .list-summary {
    align-items: flex-start;
    flex-direction: column;
    padding: 12px 16px;
  }

  .desktop-table-wrap {
    display: none;
  }

  .mobile-list {
    display: grid;
    gap: 10px;
    padding: 12px;
  }

  .mobile-receivable {
    display: grid;
    gap: 8px;
    padding: 12px;
    background: var(--oms-bg-surface);
    border: 1px solid var(--oms-border-soft);
    border-radius: var(--oms-radius-md);
  }

  .mobile-receivable__head,
  .mobile-receivable__amounts,
  .mobile-receivable__meta {
    display: flex;
    flex-wrap: wrap;
    align-items: center;
    justify-content: space-between;
    gap: 8px;
  }

  .mobile-receivable__actions {
    justify-content: flex-end;
    padding-top: 4px;
    border-top: 1px solid var(--oms-border-soft);
  }
}
</style>

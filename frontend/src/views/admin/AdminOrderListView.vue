<script setup lang="ts">
import { computed, onMounted, reactive, ref } from 'vue'
import { MessagePlugin } from 'tdesign-vue-next'
import {
  CheckCircleIcon,
  DeleteIcon,
  MoneyIcon,
  RefreshIcon,
  RollbackIcon,
  SearchIcon,
  ViewListIcon,
} from 'tdesign-icons-vue-next'
import {
  approveOrderApi,
  changeOrderStatusApi,
  deleteOrderApi,
  getAllOrders,
  getOrderApi,
} from '@/api/orders'
import { createPaymentApi, createRefundApi } from '@/api/finance'
import type {
  OrderRecord,
  OrderStatus,
  PageResult,
  PaymentCreatePayload,
  RefundCreatePayload,
} from '@/api/types'
import { ApiBusinessError } from '@/api/types'
import ApprovalTag from '@/components/ApprovalTag.vue'
import FinanceRecordDialog from '@/components/FinanceRecordDialog.vue'
import OrderDetailDrawer from '@/components/OrderDetailDrawer.vue'
import StatusTag from '@/components/StatusTag.vue'
import { formatDateRangeValue, formatDateTime, formatMoney } from '@/utils/format'

type ConfirmAction = 'delete' | 'complete' | 'cancel' | 'approve' | 'reject'
type FinanceMode = 'payment' | 'refund'
type CompatibleOrderPage = Partial<PageResult<OrderRecord>> & {
  records?: OrderRecord[]
  content?: OrderRecord[]
  total?: number
  totalElements?: number
  size?: number
  current?: number
  pages?: number
  totalPages?: number
  number?: number
}

const filters = reactive<{
  username: string
  userId: string
  productName: string
  status: OrderStatus | ''
  dateRange: [string, string] | []
}>({
  username: '',
  userId: '',
  productName: '',
  status: '',
  dateRange: [],
})

const page = reactive({
  current: 1,
  pageSize: 10,
})

const listState = reactive<PageResult<OrderRecord>>({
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

const detailVisible = ref(false)
const detailLoading = ref(false)
const detailOrder = ref<OrderRecord | null>(null)

const confirmVisible = ref(false)
const confirmAction = ref<ConfirmAction>('delete')
const confirming = ref(false)
const activeOrder = ref<OrderRecord | null>(null)
const financeVisible = ref(false)
const financeMode = ref<FinanceMode>('payment')
const financeSubmitting = ref(false)
const financeOrder = ref<OrderRecord | null>(null)

const statusOptions = [
  { label: '全部状态', value: '' },
  { label: '待处理', value: 0 },
  { label: '已完成', value: 1 },
  { label: '已取消', value: 2 },
]

const orderRows = computed(() => (Array.isArray(listState.records) ? listState.records : []))

function displayProductName(order: OrderRecord) {
  const items = order.items?.length ? order.items : []
  const firstName =
    items[0]?.productNameSnapshot ||
    items[0]?.productName ||
    order.productNameSnapshot ||
    order.productName
  const count = order.itemCount || items.length
  return count > 1 ? `${firstName} 等 ${count} 项` : firstName
}

function displayProductTitle(order: OrderRecord) {
  if (!order.items?.length) {
    return displayProductName(order)
  }
  return order.items.map((item) => item.productNameSnapshot || item.productName).join(' / ')
}

const confirmConfig = computed(() => {
  const order = activeOrder.value

  if (confirmAction.value === 'complete') {
    return {
      header: '确认完成订单',
      body: '确认将该订单标记为已完成？完成后不可再编辑或删除。',
      button: '标记完成',
      theme: 'success' as const,
      summary: order,
    }
  }

  if (confirmAction.value === 'approve') {
    return {
      header: '确认审批通过',
      body: '确认通过该订单的优惠审批？通过后订单可继续完成。',
      button: '审批通过',
      theme: 'success' as const,
      summary: order,
    }
  }

  if (confirmAction.value === 'reject') {
    return {
      header: '确认审批拒绝',
      body: '确认拒绝该订单的优惠审批？拒绝后订单不可完成，需业务员调整优惠后重新触发审批。',
      button: '审批拒绝',
      theme: 'danger' as const,
      summary: order,
    }
  }

  if (confirmAction.value === 'cancel') {
    return {
      header: '确认取消订单',
      body: '确认取消该订单？取消后不可再编辑，仅可删除。',
      button: '确认取消',
      theme: 'warning' as const,
      summary: order,
    }
  }

  return {
    header: '确认删除订单',
    body: '删除后数据不可恢复，确认删除该订单？',
    button: '删除',
    theme: 'danger' as const,
    summary: order,
  }
})

function resolveUserId() {
  const value = filters.userId.trim()

  if (!value) {
    return undefined
  }

  const parsed = Number(value)
  if (!Number.isInteger(parsed) || parsed <= 0) {
    MessagePlugin.warning('用户 ID 必须为正整数')
    return null
  }

  return parsed
}

function buildQuery(userId?: number) {
  const [startTime, endTime] = filters.dateRange

  return {
    page: page.current,
    size: page.pageSize,
    username: filters.username.trim() || undefined,
    userId,
    productName: filters.productName.trim() || undefined,
    status: filters.status === '' ? undefined : filters.status,
    startTime: startTime || undefined,
    endTime: endTime || undefined,
  }
}

function updateRefreshTime() {
  const now = new Date()
  const pad = (value: number) => String(value).padStart(2, '0')
  lastRefreshAt.value = `${now.getFullYear()}-${pad(now.getMonth() + 1)}-${pad(now.getDate())} ${pad(now.getHours())}:${pad(now.getMinutes())}:${pad(now.getSeconds())}`
}

function normalizePageResult(data: CompatibleOrderPage) {
  const records = Array.isArray(data.records)
    ? data.records
    : Array.isArray(data.content)
      ? data.content
      : []
  const total = Number(data.total ?? data.totalElements ?? records.length)
  const size = Number(data.size ?? page.pageSize)
  const current = Number(
    data.current ?? (typeof data.number === 'number' ? data.number + 1 : page.current)
  )
  const pages = Number(data.pages ?? data.totalPages ?? Math.ceil(total / Math.max(size, 1)))

  return {
    records,
    total,
    size,
    current,
    pages,
  }
}

async function fetchOrders(options: { keepPage?: boolean } = {}) {
  if (!options.keepPage) {
    page.current = 1
  }

  const userId = resolveUserId()
  if (userId === null) {
    return
  }

  loading.value = true
  loadError.value = ''

  try {
    const data = normalizePageResult(await getAllOrders(buildQuery(userId)))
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
    const message = error instanceof Error ? error.message : '订单列表加载失败'
    loadError.value = message
    MessagePlugin.error(message)
  } finally {
    loading.value = false
  }
}

function resetFilters() {
  filters.username = ''
  filters.userId = ''
  filters.productName = ''
  filters.status = ''
  filters.dateRange = []
  fetchOrders()
}

function onDateRangeChange(value: unknown) {
  filters.dateRange = formatDateRangeValue(value)
}

function onPageChange(pageInfo: { current: number; pageSize: number }) {
  page.current = pageInfo.current
  page.pageSize = pageInfo.pageSize
  fetchOrders({ keepPage: true })
}

async function openDetail(order: OrderRecord) {
  detailVisible.value = true
  detailLoading.value = true
  detailOrder.value = order

  try {
    detailOrder.value = await getOrderApi(order.id)
  } catch (error) {
    handleActionError(error)
    detailVisible.value = false
  } finally {
    detailLoading.value = false
  }
}

function openConfirm(action: ConfirmAction, order: OrderRecord) {
  activeOrder.value = order
  confirmAction.value = action
  confirmVisible.value = true
}

function openFinanceDialog(mode: FinanceMode, order: OrderRecord) {
  financeMode.value = mode
  financeOrder.value = order
  financeVisible.value = true
}

async function refreshDetailOrder(orderId: number) {
  if (!detailVisible.value || detailOrder.value?.id !== orderId) {
    return
  }

  detailLoading.value = true
  try {
    detailOrder.value = await getOrderApi(orderId)
  } catch (error) {
    handleActionError(error)
  } finally {
    detailLoading.value = false
  }
}

async function submitFinanceRecord(payload: PaymentCreatePayload | RefundCreatePayload) {
  const order = financeOrder.value

  if (!order) {
    return
  }

  financeSubmitting.value = true

  try {
    if (financeMode.value === 'payment') {
      await createPaymentApi(order.id, payload as PaymentCreatePayload)
      MessagePlugin.success('收款登记成功')
    } else {
      await createRefundApi(order.id, payload as RefundCreatePayload)
      MessagePlugin.success('退款登记成功')
    }

    financeVisible.value = false
    await fetchOrders({ keepPage: true })
    await refreshDetailOrder(order.id)
  } catch (error) {
    handleActionError(error)
  } finally {
    financeSubmitting.value = false
  }
}

async function runConfirmAction() {
  const order = activeOrder.value

  if (!order) {
    return
  }

  confirming.value = true

  try {
    if (confirmAction.value === 'delete') {
      await deleteOrderApi(order.id)
      MessagePlugin.success('订单删除成功')
    } else if (confirmAction.value === 'complete') {
      await changeOrderStatusApi(order.id, { status: 1 })
      MessagePlugin.success('订单状态已更新为已完成')
    } else if (confirmAction.value === 'approve') {
      await approveOrderApi(order.id, { action: 'APPROVE' })
      MessagePlugin.success('订单审批已通过')
    } else if (confirmAction.value === 'reject') {
      await approveOrderApi(order.id, { action: 'REJECT' })
      MessagePlugin.success('订单审批已拒绝')
    } else {
      await changeOrderStatusApi(order.id, { status: 2 })
      MessagePlugin.success('订单状态已更新为已取消')
    }

    confirmVisible.value = false
    detailVisible.value = false

    if (confirmAction.value === 'delete' && orderRows.value.length === 1 && page.current > 1) {
      page.current -= 1
    }

    await fetchOrders({ keepPage: true })
  } catch (error) {
    handleActionError(error)
  } finally {
    confirming.value = false
  }
}

function handleActionError(error: unknown) {
  if (error instanceof ApiBusinessError && [403, 404, 409].includes(error.code)) {
    MessagePlugin.warning(error.message)
    fetchOrders({ keepPage: true })
    return
  }

  const message = error instanceof Error ? error.message : '操作失败'
  MessagePlugin.error(message)
}

function hasFinanceRecords(order: OrderRecord) {
  return Number(order.receivedAmount || 0) > 0 || Number(order.refundedAmount || 0) > 0
}

function canDelete(order: OrderRecord) {
  return (order.status === 0 || order.status === 2) && !hasFinanceRecords(order)
}

function canChangeStatus(order: OrderRecord) {
  return order.status === 0
}

function canComplete(order: OrderRecord) {
  return order.status === 0 && order.approvalStatus !== 1 && order.approvalStatus !== 3
}

function canApprove(order: OrderRecord) {
  return order.status === 0 && order.approvalStatus === 1
}

function canRecordPayment(order: OrderRecord) {
  return order.status !== 2
}

function canRecordRefund(order: OrderRecord) {
  return Number(order.netReceivedAmount || 0) > 0
}

function paymentStatusTheme(status?: string | null) {
  if (status === 'PAID') return 'success'
  if (status === 'PARTIAL') return 'warning'
  if (status === 'OVERPAID') return 'danger'
  return 'default'
}

onMounted(() => {
  fetchOrders({ keepPage: true })
})
</script>

<template>
  <section class="admin-page">
    <div class="page-toolbar">
      <div>
        <h1>全站订单管理</h1>
        <p>查看和处理所有用户的订单，支持状态流转和删除。</p>
      </div>

      <div class="toolbar-actions">
        <t-button variant="outline" :loading="loading" @click="fetchOrders({ keepPage: true })">
          <template #icon>
            <RefreshIcon />
          </template>
          刷新
        </t-button>
      </div>
    </div>

    <div class="workspace">
      <form class="filter-bar" @submit.prevent="fetchOrders()">
        <label class="filter-field" for="order-username">
          <span>用户名</span>
          <t-input
            id="order-username"
            v-model="filters.username"
            clearable
            placeholder="请输入用户名"
            @enter="fetchOrders()"
          >
            <template #prefixIcon>
              <SearchIcon />
            </template>
          </t-input>
        </label>

        <label class="filter-field" for="order-user-id">
          <span>用户 ID</span>
          <t-input
            id="order-user-id"
            v-model="filters.userId"
            clearable
            placeholder="请输入用户 ID"
            @enter="fetchOrders()"
          />
        </label>

        <label class="filter-field filter-field--keyword" for="product-name">
          <span>产品名称</span>
          <t-input
            id="product-name"
            v-model="filters.productName"
            clearable
            placeholder="请输入产品名称"
            @enter="fetchOrders()"
          >
            <template #prefixIcon>
              <SearchIcon />
            </template>
          </t-input>
        </label>

        <label class="filter-field" for="order-status">
          <span>状态</span>
          <t-select id="order-status" v-model="filters.status" :options="statusOptions" />
        </label>

        <label class="filter-field filter-field--time" for="order-time">
          <span>下单时间</span>
          <t-date-range-picker
            id="order-time"
            v-model="filters.dateRange"
            enable-time-picker
            allow-input
            clearable
            format="YYYY-MM-DD HH:mm:ss"
            placeholder="开始时间,结束时间"
            @change="onDateRangeChange"
          />
        </label>

        <div class="filter-actions">
          <t-button theme="primary" type="submit" :loading="loading">查询</t-button>
          <t-button variant="outline" @click="resetFilters">重置</t-button>
        </div>
      </form>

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
          <strong>订单列表加载失败</strong>
          <p>{{ loadError }}</p>
          <t-button theme="primary" @click="fetchOrders({ keepPage: true })">重新加载</t-button>
        </div>

        <div v-else-if="!orderRows.length" class="empty-state">
          <ViewListIcon class="empty-icon" />
          <strong>暂无订单</strong>
          <p>当前筛选条件下没有订单记录。</p>
        </div>

        <template v-else>
          <div class="desktop-table-wrap">
            <table class="orders-table">
              <thead>
                <tr>
                  <th>订单编号</th>
                  <th>所属用户</th>
                  <th>产品名称</th>
                  <th class="align-right">单价</th>
                  <th class="align-center">数量</th>
                  <th class="align-right">金额</th>
                  <th>回款</th>
                  <th>状态</th>
                  <th>审批</th>
                  <th>下单时间</th>
                  <th>更新时间</th>
                  <th class="align-right action-head">操作</th>
                </tr>
              </thead>
              <tbody>
                <tr
                  v-for="order in orderRows"
                  :key="order.id"
                  :class="`row-status--${order.status}`"
                >
                  <td class="number-text order-no" :title="order.orderNo">{{ order.orderNo }}</td>
                  <td class="cell-user" :title="order.username">{{ order.username }}</td>
                  <td class="product-name" :title="displayProductTitle(order)">
                    {{ displayProductName(order) }}
                  </td>
                  <td class="number-text align-right">{{ formatMoney(order.unitPrice) }}</td>
                  <td class="number-text align-center">{{ order.quantity }}</td>
                  <td class="money-text align-right">{{ formatMoney(order.totalAmount) }}</td>
                  <td>
                    <div class="payment-cell">
                      <t-tag
                        size="small"
                        :theme="paymentStatusTheme(order.paymentStatus)"
                        variant="light"
                      >
                        {{ order.paymentStatusText || '未收款' }}
                      </t-tag>
                      <span class="money-text">{{ formatMoney(order.unpaidAmount ?? 0) }}</span>
                    </div>
                  </td>
                  <td><StatusTag :status="order.status" :text="order.statusText" /></td>
                  <td>
                    <ApprovalTag :status="order.approvalStatus" :text="order.approvalStatusText" />
                  </td>
                  <td class="number-text time-cell">{{ formatDateTime(order.createTime) }}</td>
                  <td class="number-text time-cell">{{ formatDateTime(order.updateTime) }}</td>
                  <td class="row-actions">
                    <t-button variant="text" size="small" @click="openDetail(order)">详情</t-button>
                    <t-button
                      v-if="canRecordPayment(order)"
                      theme="primary"
                      variant="text"
                      size="small"
                      @click="openFinanceDialog('payment', order)"
                    >
                      <template #icon>
                        <MoneyIcon />
                      </template>
                      收款
                    </t-button>
                    <t-button
                      v-if="canRecordRefund(order)"
                      theme="warning"
                      variant="text"
                      size="small"
                      @click="openFinanceDialog('refund', order)"
                    >
                      <template #icon>
                        <RollbackIcon />
                      </template>
                      退款
                    </t-button>
                    <t-button
                      v-if="canComplete(order)"
                      theme="success"
                      variant="text"
                      size="small"
                      @click="openConfirm('complete', order)"
                    >
                      <template #icon>
                        <CheckCircleIcon />
                      </template>
                      完成
                    </t-button>
                    <t-button
                      v-if="canApprove(order)"
                      theme="success"
                      variant="text"
                      size="small"
                      @click="openConfirm('approve', order)"
                    >
                      审批通过
                    </t-button>
                    <t-button
                      v-if="canApprove(order)"
                      theme="danger"
                      variant="text"
                      size="small"
                      @click="openConfirm('reject', order)"
                    >
                      审批拒绝
                    </t-button>
                    <t-button
                      v-if="canChangeStatus(order)"
                      theme="warning"
                      variant="text"
                      size="small"
                      @click="openConfirm('cancel', order)"
                    >
                      取消订单
                    </t-button>
                    <t-button
                      v-if="canDelete(order)"
                      theme="danger"
                      variant="text"
                      size="small"
                      @click="openConfirm('delete', order)"
                    >
                      <template #icon>
                        <DeleteIcon />
                      </template>
                      删除
                    </t-button>
                  </td>
                </tr>
              </tbody>
            </table>
          </div>

          <div class="mobile-list">
            <article
              v-for="order in orderRows"
              :key="order.id"
              class="mobile-order"
              :class="`row-status--${order.status}`"
            >
              <div class="mobile-order__head">
                <span class="number-text">{{ order.orderNo }}</span>
                <div class="mobile-order__tags">
                  <StatusTag :status="order.status" :text="order.statusText" />
                  <ApprovalTag :status="order.approvalStatus" :text="order.approvalStatusText" />
                </div>
              </div>
              <strong :title="displayProductTitle(order)">{{ displayProductName(order) }}</strong>
              <span class="mobile-order__user">用户：{{ order.username }}</span>
              <div class="mobile-order__meta">
                <span
                  >数量 <b class="number-text">{{ order.quantity }}</b></span
                >
                <span class="money-text">{{ formatMoney(order.totalAmount) }}</span>
              </div>
              <div class="mobile-order__finance">
                <t-tag
                  size="small"
                  :theme="paymentStatusTheme(order.paymentStatus)"
                  variant="light"
                >
                  {{ order.paymentStatusText || '未收款' }}
                </t-tag>
                <span
                  >未收 <b class="money-text">{{ formatMoney(order.unpaidAmount ?? 0) }}</b></span
                >
              </div>
              <p class="number-text">{{ formatDateTime(order.createTime) }}</p>
              <div class="mobile-order__actions">
                <t-button variant="text" size="small" @click="openDetail(order)">详情</t-button>
                <t-button
                  v-if="canRecordPayment(order)"
                  theme="primary"
                  variant="text"
                  size="small"
                  @click="openFinanceDialog('payment', order)"
                  >收款</t-button
                >
                <t-button
                  v-if="canRecordRefund(order)"
                  theme="warning"
                  variant="text"
                  size="small"
                  @click="openFinanceDialog('refund', order)"
                  >退款</t-button
                >
                <t-button
                  v-if="canComplete(order)"
                  theme="success"
                  variant="text"
                  size="small"
                  @click="openConfirm('complete', order)"
                  >完成</t-button
                >
                <t-button
                  v-if="canApprove(order)"
                  theme="success"
                  variant="text"
                  size="small"
                  @click="openConfirm('approve', order)"
                  >审批通过</t-button
                >
                <t-button
                  v-if="canApprove(order)"
                  theme="danger"
                  variant="text"
                  size="small"
                  @click="openConfirm('reject', order)"
                  >审批拒绝</t-button
                >
                <t-button
                  v-if="canChangeStatus(order)"
                  theme="warning"
                  variant="text"
                  size="small"
                  @click="openConfirm('cancel', order)"
                  >取消</t-button
                >
                <t-button
                  v-if="canDelete(order)"
                  theme="danger"
                  variant="text"
                  size="small"
                  @click="openConfirm('delete', order)"
                  >删除</t-button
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

    <OrderDetailDrawer
      v-model:visible="detailVisible"
      :order="detailOrder"
      :loading="detailLoading"
      show-approval-actions
      show-finance-actions
      @delete="openConfirm('delete', $event)"
      @complete="openConfirm('complete', $event)"
      @cancel-order="openConfirm('cancel', $event)"
      @approve="openConfirm('approve', $event)"
      @reject="openConfirm('reject', $event)"
      @payment="openFinanceDialog('payment', $event)"
      @refund="openFinanceDialog('refund', $event)"
    />

    <FinanceRecordDialog
      v-model:visible="financeVisible"
      :mode="financeMode"
      :order="financeOrder"
      :submitting="financeSubmitting"
      @submit="submitFinanceRecord"
    />

    <t-dialog
      v-model:visible="confirmVisible"
      attach="body"
      :header="confirmConfig.header"
      width="420px"
      :confirm-btn="{
        content: confirmConfig.button,
        theme: confirmConfig.theme,
        loading: confirming,
      }"
      cancel-btn="取消"
      @confirm="runConfirmAction"
    >
      <div class="confirm-body">
        <p>{{ confirmConfig.body }}</p>
        <div v-if="confirmConfig.summary" class="confirm-summary">
          <span class="number-text">{{ confirmConfig.summary.orderNo }}</span>
          <strong>{{ displayProductName(confirmConfig.summary) }}</strong>
          <span class="money-text">{{ formatMoney(confirmConfig.summary.totalAmount) }}</span>
        </div>
      </div>
    </t-dialog>
  </section>
</template>

<style scoped>
.admin-page {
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
.mobile-order__actions,
.mobile-order__tags {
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
  grid-template-columns:
    minmax(180px, 0.9fr)
    minmax(132px, 0.6fr)
    minmax(220px, 1.1fr)
    minmax(150px, 0.7fr)
    minmax(300px, 1.4fr)
    auto;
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

.orders-table {
  width: 100%;
  min-width: 2140px;
  border-collapse: collapse;
  table-layout: fixed;
}

.orders-table th,
.orders-table td {
  height: 52px;
  padding: 0 12px;
  border-bottom: 1px solid var(--oms-border-soft);
  text-align: left;
  vertical-align: middle;
}

.orders-table th {
  color: var(--oms-text-muted);
  font-size: 13px;
  font-weight: 700;
  background: #f8faf6;
}

.orders-table tbody tr {
  transition: background-color 160ms ease;
}

.orders-table tbody td:first-child {
  position: relative;
}

.orders-table tbody td:first-child::before {
  position: absolute;
  top: 8px;
  bottom: 8px;
  left: 0;
  width: 3px;
  content: '';
  border-radius: 0 2px 2px 0;
}

.orders-table tbody tr:hover {
  background: #fbfcf8;
}

.orders-table tbody tr.row-status--0 td:first-child::before,
.mobile-order.row-status--0::before {
  background: var(--oms-status-pending);
}

.orders-table tbody tr.row-status--1 td:first-child::before,
.mobile-order.row-status--1::before {
  background: var(--oms-status-done);
}

.orders-table tbody tr.row-status--2 td:first-child::before,
.mobile-order.row-status--2::before {
  background: var(--oms-status-cancelled);
}

.orders-table th:nth-child(1),
.orders-table td:nth-child(1) {
  width: 180px;
}

.orders-table th:nth-child(2),
.orders-table td:nth-child(2) {
  width: 120px;
}

.orders-table th:nth-child(3),
.orders-table td:nth-child(3) {
  width: 280px;
}

.orders-table th:nth-child(4),
.orders-table td:nth-child(4) {
  width: 104px;
}

.orders-table th:nth-child(5),
.orders-table td:nth-child(5) {
  width: 76px;
}

.orders-table th:nth-child(6),
.orders-table td:nth-child(6) {
  width: 124px;
}

.orders-table th:nth-child(7),
.orders-table td:nth-child(7) {
  width: 136px;
}

.orders-table th:nth-child(8),
.orders-table td:nth-child(8) {
  width: 108px;
}

.orders-table th:nth-child(9),
.orders-table td:nth-child(9) {
  width: 108px;
}

.orders-table th:nth-child(10),
.orders-table td:nth-child(10),
.orders-table th:nth-child(11),
.orders-table td:nth-child(11) {
  width: 168px;
}

.orders-table th:nth-child(12),
.orders-table td:nth-child(12) {
  width: 540px;
}

.align-right {
  text-align: right !important;
}

.align-center {
  text-align: center !important;
}

.order-no,
.product-name,
.cell-user,
.time-cell {
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.row-actions {
  justify-content: flex-end;
  flex-wrap: nowrap;
  min-width: 540px;
  white-space: nowrap;
}

.row-actions :deep(.t-button) {
  flex: 0 0 auto;
  min-width: max-content;
}

.row-actions :deep(.t-button__text) {
  overflow: visible;
  text-overflow: clip;
  white-space: nowrap;
}

.mobile-list {
  display: none;
}

.payment-cell {
  display: grid;
  gap: 4px;
  min-width: 0;
}

.payment-cell .money-text {
  font-size: 12px;
  font-weight: 600;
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

.confirm-body {
  display: grid;
  gap: 14px;
}

.confirm-body p {
  margin: 0;
  color: var(--oms-text-secondary);
  line-height: 1.7;
}

.confirm-summary {
  display: grid;
  gap: 4px;
  padding: 12px;
  background: var(--oms-bg-raised);
  border: 1px solid var(--oms-border-soft);
  border-left: 3px solid var(--oms-danger);
  border-radius: var(--oms-radius-md);
}

.mobile-order__user {
  color: var(--oms-text-muted);
  font-size: 13px;
}

.mobile-order__finance {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 8px;
  color: var(--oms-text-secondary);
  font-size: 13px;
}

@media (max-width: 1180px) {
  .filter-bar {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }

  .filter-field--time {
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

  .filter-bar {
    grid-template-columns: minmax(0, 1fr);
  }

  .filter-field--time {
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

  .mobile-order {
    position: relative;
    display: grid;
    gap: 8px;
    padding: 12px 12px 12px 14px;
    background: var(--oms-bg-surface);
    border: 1px solid var(--oms-border-soft);
    border-radius: var(--oms-radius-md);
  }

  .mobile-order::before {
    position: absolute;
    top: 10px;
    bottom: 10px;
    left: 0;
    width: 3px;
    content: '';
    border-radius: 0 2px 2px 0;
  }

  .mobile-order__head,
  .mobile-order__meta {
    display: flex;
    align-items: center;
    justify-content: space-between;
    gap: 10px;
  }

  .mobile-order__tags {
    flex-wrap: wrap;
    justify-content: flex-end;
  }

  .mobile-order p {
    margin: 0;
    color: var(--oms-text-muted);
    font-size: 13px;
  }

  .mobile-order__actions {
    flex-wrap: wrap;
  }

  .pagination-row {
    justify-content: flex-start;
    overflow-x: auto;
  }
}
</style>

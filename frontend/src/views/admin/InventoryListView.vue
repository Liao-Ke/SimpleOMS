<script setup lang="ts">
import { computed, onMounted, reactive, ref } from 'vue'
import { MessagePlugin } from 'tdesign-vue-next'
import {
  AddIcon,
  AdjustmentIcon,
  DataBaseIcon,
  HistoryIcon,
  RefreshIcon,
  SearchIcon,
  ViewListIcon,
} from 'tdesign-icons-vue-next'
import {
  adjustInventory,
  inboundInventory,
  listInventory,
  listInventoryFlows,
} from '@/api/inventory'
import type {
  InventoryFlowRecord,
  InventoryFlowType,
  InventoryRecord,
  PageResult,
} from '@/api/types'
import { formatDateTime } from '@/utils/format'

type ViewMode = 'inventory' | 'flows'
type OperationMode = 'inbound' | 'adjust'

const activeView = ref<ViewMode>('inventory')

const inventoryState = reactive<PageResult<InventoryRecord>>({
  records: [],
  total: 0,
  size: 10,
  current: 1,
  pages: 0,
})
const flowState = reactive<PageResult<InventoryFlowRecord>>({
  records: [],
  total: 0,
  size: 10,
  current: 1,
  pages: 0,
})

const inventoryLoading = ref(false)
const flowLoading = ref(false)
const inventoryInitialLoaded = ref(false)
const flowInitialLoaded = ref(false)
const inventoryError = ref('')
const flowError = ref('')
const inventoryRefreshAt = ref('')
const flowRefreshAt = ref('')

const inventoryPage = reactive({ current: 1, pageSize: 10 })
const flowPage = reactive({ current: 1, pageSize: 10 })
const keyword = ref('')
const warningOnly = ref(false)
const flowTypeFilter = ref<InventoryFlowType | ''>('')
const orderNoFilter = ref('')

const operationVisible = ref(false)
const operationMode = ref<OperationMode>('inbound')
const operationSubmitting = ref(false)
const operationForm = reactive<{
  productId?: number
  quantity: number
  actualStock: number
  remark: string
}>({
  productId: undefined,
  quantity: 1,
  actualStock: 0,
  remark: '',
})
const operationError = reactive({
  productId: '',
  quantity: '',
  actualStock: '',
})

const flowTypeOptions: Array<{ label: string; value: InventoryFlowType | '' }> = [
  { label: '全部类型', value: '' },
  { label: '入库', value: 'INBOUND' },
  { label: '库存调整', value: 'ADJUSTMENT' },
  { label: '订单占用', value: 'ORDER_OCCUPY' },
  { label: '占用调整', value: 'ORDER_OCCUPY_ADJUST' },
  { label: '订单释放', value: 'ORDER_RELEASE' },
  { label: '出库扣减', value: 'OUTBOUND' },
  { label: '退货入库', value: 'RETURN_INBOUND' },
]

const inventoryRows = computed(() =>
  Array.isArray(inventoryState.records) ? inventoryState.records : []
)
const flowRows = computed(() => (Array.isArray(flowState.records) ? flowState.records : []))
const selectedInventory = computed(() =>
  inventoryRows.value.find((item) => item.productId === operationForm.productId)
)

const inventorySummary = computed(() => {
  return inventoryRows.value.reduce(
    (summary, item) => {
      summary.actual += item.actualStock
      summary.occupied += item.occupiedStock
      summary.available += item.availableStock
      if (item.warning) summary.warning += 1
      return summary
    },
    { actual: 0, occupied: 0, available: 0, warning: 0 }
  )
})

const operationTitle = computed(() => (operationMode.value === 'inbound' ? '商品入库' : '库存调整'))

function updateRefreshTime(target: 'inventory' | 'flows') {
  const now = new Date()
  const pad = (value: number) => String(value).padStart(2, '0')
  const value = `${now.getFullYear()}-${pad(now.getMonth() + 1)}-${pad(now.getDate())} ${pad(now.getHours())}:${pad(now.getMinutes())}:${pad(now.getSeconds())}`

  if (target === 'inventory') {
    inventoryRefreshAt.value = value
  } else {
    flowRefreshAt.value = value
  }
}

async function fetchInventory(options: { keepPage?: boolean } = {}) {
  if (!options.keepPage) inventoryPage.current = 1

  inventoryLoading.value = true
  inventoryError.value = ''

  try {
    const data = await listInventory({
      page: inventoryPage.current,
      size: inventoryPage.pageSize,
      keyword: keyword.value.trim() || undefined,
      warningOnly: warningOnly.value || undefined,
    })

    inventoryState.records = data.records
    inventoryState.total = data.total
    inventoryState.size = data.size
    inventoryState.current = data.current
    inventoryState.pages = data.pages
    inventoryPage.current = data.current
    inventoryPage.pageSize = data.size
    inventoryInitialLoaded.value = true
    updateRefreshTime('inventory')
  } catch (error) {
    const message = error instanceof Error ? error.message : '库存列表加载失败'
    inventoryError.value = message
    MessagePlugin.error(message)
  } finally {
    inventoryLoading.value = false
  }
}

async function fetchFlows(options: { keepPage?: boolean } = {}) {
  if (!options.keepPage) flowPage.current = 1

  flowLoading.value = true
  flowError.value = ''

  try {
    const data = await listInventoryFlows({
      page: flowPage.current,
      size: flowPage.pageSize,
      flowType: flowTypeFilter.value || undefined,
      orderNo: orderNoFilter.value.trim() || undefined,
    })

    flowState.records = data.records
    flowState.total = data.total
    flowState.size = data.size
    flowState.current = data.current
    flowState.pages = data.pages
    flowPage.current = data.current
    flowPage.pageSize = data.size
    flowInitialLoaded.value = true
    updateRefreshTime('flows')
  } catch (error) {
    const message = error instanceof Error ? error.message : '库存流水加载失败'
    flowError.value = message
    MessagePlugin.error(message)
  } finally {
    flowLoading.value = false
  }
}

function refreshCurrentView() {
  if (activeView.value === 'inventory') {
    fetchInventory({ keepPage: true })
  } else {
    fetchFlows({ keepPage: true })
  }
}

function onInventoryPageChange(pageInfo: { current: number; pageSize: number }) {
  inventoryPage.current = pageInfo.current
  inventoryPage.pageSize = pageInfo.pageSize
  fetchInventory({ keepPage: true })
}

function onFlowPageChange(pageInfo: { current: number; pageSize: number }) {
  flowPage.current = pageInfo.current
  flowPage.pageSize = pageInfo.pageSize
  fetchFlows({ keepPage: true })
}

function resetInventoryFilters() {
  keyword.value = ''
  warningOnly.value = false
  fetchInventory()
}

function resetFlowFilters() {
  flowTypeFilter.value = ''
  orderNoFilter.value = ''
  fetchFlows()
}

function clearOperationError() {
  operationError.productId = ''
  operationError.quantity = ''
  operationError.actualStock = ''
}

function openOperation(mode: OperationMode, row?: InventoryRecord) {
  clearOperationError()
  operationMode.value = mode
  operationForm.productId = row?.productId ?? inventoryRows.value[0]?.productId
  operationForm.quantity = 1
  operationForm.actualStock = row?.actualStock ?? selectedInventory.value?.actualStock ?? 0
  operationForm.remark = ''
  operationVisible.value = true
}

function onOperationProductChange(value: unknown) {
  const productId = Number(value)
  const inventory = inventoryRows.value.find((item) => item.productId === productId)
  operationForm.actualStock = inventory?.actualStock ?? 0
}

function validateOperation() {
  clearOperationError()
  let valid = true

  if (!operationForm.productId) {
    operationError.productId = '请选择商品'
    valid = false
  }

  if (operationMode.value === 'inbound') {
    if (!Number.isInteger(operationForm.quantity) || operationForm.quantity <= 0) {
      operationError.quantity = '入库数量必须为正整数'
      valid = false
    }
  } else if (!Number.isInteger(operationForm.actualStock) || operationForm.actualStock < 0) {
    operationError.actualStock = '调整后实际库存必须为非负整数'
    valid = false
  }

  return valid
}

async function submitOperation() {
  if (!validateOperation() || !operationForm.productId) return

  operationSubmitting.value = true

  try {
    if (operationMode.value === 'inbound') {
      await inboundInventory({
        productId: operationForm.productId,
        quantity: operationForm.quantity,
        remark: operationForm.remark.trim() || undefined,
      })
      MessagePlugin.success('入库成功')
    } else {
      await adjustInventory({
        productId: operationForm.productId,
        actualStock: operationForm.actualStock,
        remark: operationForm.remark.trim() || undefined,
      })
      MessagePlugin.success('库存调整成功')
    }

    operationVisible.value = false
    await fetchInventory({ keepPage: true })
    if (flowInitialLoaded.value) {
      await fetchFlows({ keepPage: true })
    }
  } catch (error) {
    const message = error instanceof Error ? error.message : '库存操作失败'
    MessagePlugin.error(message)
  } finally {
    operationSubmitting.value = false
  }
}

function flowTheme(type: InventoryFlowType) {
  if (type === 'INBOUND' || type === 'RETURN_INBOUND') return 'success'
  if (type === 'ADJUSTMENT' || type === 'ORDER_OCCUPY_ADJUST') return 'warning'
  if (type === 'OUTBOUND') return 'danger'
  return 'primary'
}

function changeClass(value: number) {
  return {
    'change-text': true,
    'change-text--up': value > 0,
    'change-text--down': value < 0,
  }
}

function formatChange(value: number) {
  if (value > 0) return `+${value}`
  return String(value)
}

function productLabel(row: InventoryRecord) {
  return `${row.productName} ${row.productNo ? `(${row.productNo})` : `#${row.productId}`}`
}

onMounted(() => {
  fetchInventory({ keepPage: true })
  fetchFlows({ keepPage: true })
})
</script>

<template>
  <section class="inventory-page">
    <div class="page-toolbar">
      <div>
        <h1>库存管理</h1>
        <p>维护商品实际库存、占用库存、可用库存和库存流水。</p>
      </div>

      <div class="toolbar-actions">
        <t-button
          variant="outline"
          :loading="inventoryLoading || flowLoading"
          @click="refreshCurrentView"
        >
          <template #icon><RefreshIcon /></template>
          刷新
        </t-button>
        <t-button theme="primary" @click="openOperation('inbound')">
          <template #icon><AddIcon /></template>
          入库
        </t-button>
      </div>
    </div>

    <div class="workspace">
      <div class="view-switch">
        <t-radio-group v-model="activeView" variant="default-filled">
          <t-radio-button value="inventory">
            <DataBaseIcon />
            库存列表
          </t-radio-button>
          <t-radio-button value="flows">
            <HistoryIcon />
            库存流水
          </t-radio-button>
        </t-radio-group>
      </div>

      <template v-if="activeView === 'inventory'">
        <form class="filter-bar filter-bar--inventory" @submit.prevent="fetchInventory()">
          <label class="filter-field" for="inventory-search">
            <span>商品关键词</span>
            <t-input
              id="inventory-search"
              v-model="keyword"
              clearable
              placeholder="编号、名称、分类、规格"
              @enter="fetchInventory()"
            >
              <template #prefixIcon><SearchIcon /></template>
            </t-input>
          </label>

          <label class="check-field">
            <t-checkbox v-model="warningOnly" />
            仅看预警
          </label>

          <div class="filter-actions">
            <t-button theme="primary" type="submit" :loading="inventoryLoading">搜索</t-button>
            <t-button variant="outline" @click="resetInventoryFilters">重置</t-button>
          </div>
        </form>

        <div class="metric-row">
          <div class="metric-item">
            <span>当前页实际</span>
            <strong class="number-text">{{ inventorySummary.actual }}</strong>
          </div>
          <div class="metric-item">
            <span>当前页占用</span>
            <strong class="number-text">{{ inventorySummary.occupied }}</strong>
          </div>
          <div class="metric-item">
            <span>当前页可用</span>
            <strong class="number-text">{{ inventorySummary.available }}</strong>
          </div>
          <div class="metric-item metric-item--warning">
            <span>当前页预警</span>
            <strong class="number-text">{{ inventorySummary.warning }}</strong>
          </div>
        </div>

        <div class="list-summary">
          <div>
            <strong class="number-text">共 {{ inventoryState.total }} 条</strong>
            <span>每页 {{ inventoryPage.pageSize }} 条</span>
            <span v-if="inventoryRefreshAt">最近刷新：{{ inventoryRefreshAt }}</span>
          </div>
          <span class="summary-status" :class="{ 'summary-status--loading': inventoryLoading }">
            {{ inventoryLoading ? '查询中' : inventoryError ? '请求失败' : '列表就绪' }}
          </span>
        </div>

        <div
          class="table-region"
          :class="{ 'table-region--loading': inventoryLoading && inventoryInitialLoaded }"
        >
          <div v-if="!inventoryInitialLoaded && inventoryLoading" class="table-skeleton">
            <t-skeleton v-for="item in 6" :key="item" theme="paragraph" />
          </div>

          <div v-else-if="inventoryError" class="empty-state">
            <ViewListIcon class="empty-icon" />
            <strong>库存列表加载失败</strong>
            <p>{{ inventoryError }}</p>
            <t-button theme="primary" @click="fetchInventory({ keepPage: true })"
              >重新加载</t-button
            >
          </div>

          <div v-else-if="!inventoryRows.length" class="empty-state">
            <DataBaseIcon class="empty-icon" />
            <strong>暂无库存记录</strong>
            <p>当前筛选条件下没有库存记录。</p>
          </div>

          <template v-else>
            <div class="desktop-table-wrap">
              <table class="data-table inventory-table">
                <thead>
                  <tr>
                    <th>商品</th>
                    <th>状态</th>
                    <th class="align-right">实际库存</th>
                    <th class="align-right">占用库存</th>
                    <th class="align-right">可用库存</th>
                    <th class="align-center">预警</th>
                    <th>更新时间</th>
                    <th class="align-right action-head">操作</th>
                  </tr>
                </thead>
                <tbody>
                  <tr v-for="item in inventoryRows" :key="item.id">
                    <td>
                      <div class="cell-main">
                        <strong>{{ item.productName }}</strong>
                        <span class="number-text">{{
                          item.productNo || `#${item.productId}`
                        }}</span>
                        <small>{{
                          [item.category, item.spec, item.unit].filter(Boolean).join(' / ') || '-'
                        }}</small>
                      </div>
                    </td>
                    <td>
                      <t-tag size="small" variant="light">{{ item.productStatusText }}</t-tag>
                    </td>
                    <td class="align-right number-text">{{ item.actualStock }}</td>
                    <td class="align-right number-text">{{ item.occupiedStock }}</td>
                    <td class="align-right">
                      <strong class="number-text">{{ item.availableStock }}</strong>
                    </td>
                    <td class="align-center">
                      <t-tag
                        size="small"
                        :theme="item.warning ? 'warning' : 'success'"
                        variant="light"
                      >
                        {{ item.warning ? `低于 ${item.warningStock}` : '正常' }}
                      </t-tag>
                    </td>
                    <td class="number-text time-cell">{{ formatDateTime(item.updateTime) }}</td>
                    <td class="row-actions">
                      <t-button variant="text" size="small" @click="openOperation('inbound', item)">
                        <template #icon><AddIcon /></template>
                        入库
                      </t-button>
                      <t-button
                        variant="text"
                        theme="warning"
                        size="small"
                        @click="openOperation('adjust', item)"
                      >
                        <template #icon><AdjustmentIcon /></template>
                        调整
                      </t-button>
                    </td>
                  </tr>
                </tbody>
              </table>
            </div>

            <div class="mobile-list">
              <article v-for="item in inventoryRows" :key="item.id" class="mobile-card">
                <div class="mobile-card__head">
                  <div>
                    <strong>{{ item.productName }}</strong>
                    <span class="number-text">{{ item.productNo || `#${item.productId}` }}</span>
                  </div>
                  <t-tag size="small" :theme="item.warning ? 'warning' : 'success'" variant="light">
                    {{ item.warning ? '预警' : '正常' }}
                  </t-tag>
                </div>
                <div class="mobile-card__stock">
                  <span
                    >实际 <b class="number-text">{{ item.actualStock }}</b></span
                  >
                  <span
                    >占用 <b class="number-text">{{ item.occupiedStock }}</b></span
                  >
                  <span
                    >可用 <b class="number-text">{{ item.availableStock }}</b></span
                  >
                </div>
                <div class="mobile-card__meta">
                  <span>{{
                    [item.category, item.spec, item.unit].filter(Boolean).join(' / ') || '-'
                  }}</span>
                  <span class="number-text">{{ formatDateTime(item.updateTime) }}</span>
                </div>
                <div class="mobile-card__actions">
                  <t-button variant="text" size="small" @click="openOperation('inbound', item)"
                    >入库</t-button
                  >
                  <t-button
                    variant="text"
                    theme="warning"
                    size="small"
                    @click="openOperation('adjust', item)"
                    >调整</t-button
                  >
                </div>
              </article>
            </div>
          </template>
        </div>

        <div v-if="inventoryState.total > 0" class="pagination-row">
          <t-pagination
            :current="inventoryPage.current"
            :page-size="inventoryPage.pageSize"
            :total="inventoryState.total"
            :page-size-options="[10, 20, 50]"
            show-jumper
            @change="onInventoryPageChange"
          />
        </div>
      </template>

      <template v-else>
        <form class="filter-bar filter-bar--flows" @submit.prevent="fetchFlows()">
          <label class="filter-field" for="flow-type">
            <span>流水类型</span>
            <t-select id="flow-type" v-model="flowTypeFilter">
              <t-option
                v-for="item in flowTypeOptions"
                :key="item.value || 'ALL'"
                :value="item.value"
                :label="item.label"
              />
            </t-select>
          </label>

          <label class="filter-field" for="flow-order">
            <span>订单编号</span>
            <t-input
              id="flow-order"
              v-model="orderNoFilter"
              clearable
              placeholder="输入订单编号"
              @enter="fetchFlows()"
            >
              <template #prefixIcon><SearchIcon /></template>
            </t-input>
          </label>

          <div class="filter-actions">
            <t-button theme="primary" type="submit" :loading="flowLoading">搜索</t-button>
            <t-button variant="outline" @click="resetFlowFilters">重置</t-button>
          </div>
        </form>

        <div class="list-summary">
          <div>
            <strong class="number-text">共 {{ flowState.total }} 条</strong>
            <span>每页 {{ flowPage.pageSize }} 条</span>
            <span v-if="flowRefreshAt">最近刷新：{{ flowRefreshAt }}</span>
          </div>
          <span class="summary-status" :class="{ 'summary-status--loading': flowLoading }">
            {{ flowLoading ? '查询中' : flowError ? '请求失败' : '流水就绪' }}
          </span>
        </div>

        <div
          class="table-region"
          :class="{ 'table-region--loading': flowLoading && flowInitialLoaded }"
        >
          <div v-if="!flowInitialLoaded && flowLoading" class="table-skeleton">
            <t-skeleton v-for="item in 6" :key="item" theme="paragraph" />
          </div>

          <div v-else-if="flowError" class="empty-state">
            <HistoryIcon class="empty-icon" />
            <strong>库存流水加载失败</strong>
            <p>{{ flowError }}</p>
            <t-button theme="primary" @click="fetchFlows({ keepPage: true })">重新加载</t-button>
          </div>

          <div v-else-if="!flowRows.length" class="empty-state">
            <HistoryIcon class="empty-icon" />
            <strong>暂无库存流水</strong>
            <p>当前筛选条件下没有库存变化记录。</p>
          </div>

          <template v-else>
            <div class="desktop-table-wrap">
              <table class="data-table flow-table">
                <thead>
                  <tr>
                    <th>流水</th>
                    <th>商品</th>
                    <th>订单/客户</th>
                    <th class="align-right">实际变动</th>
                    <th class="align-right">占用变动</th>
                    <th class="align-right">可用变动</th>
                    <th>操作人</th>
                    <th>时间</th>
                  </tr>
                </thead>
                <tbody>
                  <tr v-for="flow in flowRows" :key="flow.id">
                    <td>
                      <div class="cell-main">
                        <strong class="number-text">{{ flow.flowNo }}</strong>
                        <t-tag size="small" :theme="flowTheme(flow.flowType)" variant="light">
                          {{ flow.flowTypeText }}
                        </t-tag>
                      </div>
                    </td>
                    <td>
                      <div class="cell-main">
                        <strong>{{ flow.productNameSnapshot }}</strong>
                        <span class="number-text">{{
                          flow.productNoSnapshot || `#${flow.productId}`
                        }}</span>
                      </div>
                    </td>
                    <td>
                      <div class="cell-main">
                        <strong class="number-text">{{ flow.orderNoSnapshot || '-' }}</strong>
                        <span>{{ flow.customerNameSnapshot || '-' }}</span>
                      </div>
                    </td>
                    <td class="align-right">
                      <div class="stock-change">
                        <span class="number-text"
                          >{{ flow.beforeActualStock }} → {{ flow.afterActualStock }}</span
                        >
                        <b :class="changeClass(flow.changeActualStock)">{{
                          formatChange(flow.changeActualStock)
                        }}</b>
                      </div>
                    </td>
                    <td class="align-right">
                      <div class="stock-change">
                        <span class="number-text"
                          >{{ flow.beforeOccupiedStock }} → {{ flow.afterOccupiedStock }}</span
                        >
                        <b :class="changeClass(flow.changeOccupiedStock)">{{
                          formatChange(flow.changeOccupiedStock)
                        }}</b>
                      </div>
                    </td>
                    <td class="align-right">
                      <div class="stock-change">
                        <span class="number-text"
                          >{{ flow.beforeAvailableStock }} → {{ flow.afterAvailableStock }}</span
                        >
                        <b :class="changeClass(flow.changeAvailableStock)">{{
                          formatChange(flow.changeAvailableStock)
                        }}</b>
                      </div>
                    </td>
                    <td>{{ flow.operatorUsernameSnapshot || '-' }}</td>
                    <td class="number-text time-cell">{{ formatDateTime(flow.createTime) }}</td>
                  </tr>
                </tbody>
              </table>
            </div>

            <div class="mobile-list">
              <article v-for="flow in flowRows" :key="flow.id" class="mobile-card">
                <div class="mobile-card__head">
                  <div>
                    <strong class="number-text">{{ flow.flowNo }}</strong>
                    <span>{{ flow.productNameSnapshot }}</span>
                  </div>
                  <t-tag size="small" :theme="flowTheme(flow.flowType)" variant="light">
                    {{ flow.flowTypeText }}
                  </t-tag>
                </div>
                <div class="mobile-card__stock">
                  <span
                    >实际
                    <b :class="changeClass(flow.changeActualStock)">{{
                      formatChange(flow.changeActualStock)
                    }}</b></span
                  >
                  <span
                    >占用
                    <b :class="changeClass(flow.changeOccupiedStock)">{{
                      formatChange(flow.changeOccupiedStock)
                    }}</b></span
                  >
                  <span
                    >可用
                    <b :class="changeClass(flow.changeAvailableStock)">{{
                      formatChange(flow.changeAvailableStock)
                    }}</b></span
                  >
                </div>
                <div class="mobile-card__meta">
                  <span class="number-text">{{ flow.orderNoSnapshot || '-' }}</span>
                  <span>{{ flow.operatorUsernameSnapshot || '-' }}</span>
                  <span class="number-text">{{ formatDateTime(flow.createTime) }}</span>
                </div>
              </article>
            </div>
          </template>
        </div>

        <div v-if="flowState.total > 0" class="pagination-row">
          <t-pagination
            :current="flowPage.current"
            :page-size="flowPage.pageSize"
            :total="flowState.total"
            :page-size-options="[10, 20, 50]"
            show-jumper
            @change="onFlowPageChange"
          />
        </div>
      </template>
    </div>

    <t-dialog
      v-model:visible="operationVisible"
      attach="body"
      :header="operationTitle"
      width="520px"
      :footer="false"
      destroy-on-close
    >
      <form class="operation-form" @submit.prevent="submitOperation">
        <div class="form-field">
          <label class="field-label" for="operation-product">商品</label>
          <t-select
            id="operation-product"
            v-model="operationForm.productId"
            filterable
            placeholder="选择商品"
            @change="onOperationProductChange"
          >
            <t-option
              v-for="item in inventoryRows"
              :key="item.productId"
              :value="item.productId"
              :label="productLabel(item)"
            />
          </t-select>
          <p v-if="operationError.productId" class="field-error">{{ operationError.productId }}</p>
        </div>

        <div v-if="selectedInventory" class="stock-preview">
          <span
            >实际 <b class="number-text">{{ selectedInventory.actualStock }}</b></span
          >
          <span
            >占用 <b class="number-text">{{ selectedInventory.occupiedStock }}</b></span
          >
          <span
            >可用 <b class="number-text">{{ selectedInventory.availableStock }}</b></span
          >
        </div>

        <div v-if="operationMode === 'inbound'" class="form-field">
          <label class="field-label" for="operation-quantity">入库数量</label>
          <t-input-number
            id="operation-quantity"
            v-model="operationForm.quantity"
            :min="1"
            :decimal-places="0"
            theme="row"
          />
          <p v-if="operationError.quantity" class="field-error">{{ operationError.quantity }}</p>
        </div>

        <div v-else class="form-field">
          <label class="field-label" for="operation-actual">调整后实际库存</label>
          <t-input-number
            id="operation-actual"
            v-model="operationForm.actualStock"
            :min="0"
            :decimal-places="0"
            theme="row"
          />
          <p v-if="operationError.actualStock" class="field-error">
            {{ operationError.actualStock }}
          </p>
        </div>

        <div class="form-field">
          <label class="field-label" for="operation-remark">备注</label>
          <t-textarea
            id="operation-remark"
            v-model="operationForm.remark"
            placeholder="填写入库来源、盘点原因或调整说明"
            :maxlength="500"
            show-limit-number
            :autosize="{ minRows: 3, maxRows: 4 }"
          />
        </div>

        <div class="dialog-actions">
          <t-button variant="outline" @click="operationVisible = false">取消</t-button>
          <t-button theme="primary" type="submit" :loading="operationSubmitting">保存</t-button>
        </div>
      </form>
    </t-dialog>
  </section>
</template>

<style scoped>
.inventory-page {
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
.mobile-card__actions {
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

.view-switch {
  padding: 14px 16px 0;
  background: var(--oms-bg-raised);
}

.view-switch :deep(.t-radio-button) {
  gap: 6px;
}

.filter-bar {
  display: grid;
  gap: 12px;
  align-items: end;
  padding: 16px;
  background: var(--oms-bg-raised);
  border-bottom: 1px solid var(--oms-border-soft);
}

.filter-bar--inventory {
  grid-template-columns: minmax(240px, 1fr) 120px auto;
}

.filter-bar--flows {
  grid-template-columns: 180px minmax(240px, 1fr) auto;
}

.filter-field {
  display: grid;
  gap: 8px;
  min-width: 0;
}

.filter-field span,
.field-label {
  color: var(--oms-text-secondary);
  font-size: 13px;
  font-weight: 600;
}

.check-field {
  display: inline-flex;
  align-items: center;
  gap: 8px;
  min-height: 32px;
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
  font-size: 24px;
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

.data-table {
  width: 100%;
  border-collapse: collapse;
  table-layout: fixed;
}

.inventory-table {
  min-width: 980px;
}

.flow-table {
  min-width: 1180px;
}

.data-table th,
.data-table td {
  height: 52px;
  padding: 0 12px;
  border-bottom: 1px solid var(--oms-border-soft);
  text-align: left;
  vertical-align: middle;
}

.data-table th {
  color: var(--oms-text-muted);
  font-size: 13px;
  font-weight: 700;
  background: #f8faf6;
}

.data-table tbody tr:hover {
  background: #fbfcf8;
}

.align-right {
  text-align: right !important;
}

.align-center {
  text-align: center !important;
}

.action-head {
  width: 150px;
}

.cell-main {
  display: grid;
  gap: 4px;
  min-width: 0;
}

.cell-main strong,
.cell-main span,
.cell-main small {
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.cell-main small {
  color: var(--oms-text-muted);
}

.time-cell {
  color: var(--oms-text-secondary);
  font-size: 13px;
}

.row-actions {
  justify-content: flex-end;
}

.stock-change {
  display: grid;
  gap: 4px;
}

.change-text {
  font-family: var(--oms-font-number);
  font-variant-numeric: tabular-nums;
}

.change-text--up {
  color: var(--oms-status-done);
}

.change-text--down {
  color: var(--oms-danger);
}

.empty-state {
  display: grid;
  justify-items: center;
  align-content: center;
  gap: 10px;
  min-height: 360px;
  padding: 24px;
  color: var(--oms-text-secondary);
  text-align: center;
}

.empty-state strong,
.empty-state p {
  margin: 0;
}

.empty-state strong {
  color: var(--oms-text-primary);
  font-size: 18px;
}

.empty-icon {
  width: 40px;
  height: 40px;
  color: var(--oms-brand);
}

.pagination-row {
  display: flex;
  justify-content: flex-end;
  padding: 14px 16px;
  border-top: 1px solid var(--oms-border-soft);
}

.mobile-list {
  display: none;
}

.mobile-card {
  display: grid;
  gap: 12px;
  padding: 14px 16px;
  border-bottom: 1px solid var(--oms-border-soft);
}

.mobile-card__head {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 12px;
}

.mobile-card__head > div {
  display: grid;
  gap: 4px;
  min-width: 0;
}

.mobile-card__head strong,
.mobile-card__head span {
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.mobile-card__stock,
.stock-preview {
  display: grid;
  grid-template-columns: repeat(3, minmax(0, 1fr));
  gap: 8px;
}

.mobile-card__stock span,
.stock-preview span {
  min-width: 0;
  padding: 8px;
  color: var(--oms-text-secondary);
  background: var(--oms-bg-subtle);
  border-radius: var(--oms-radius-sm);
}

.mobile-card__meta {
  display: flex;
  flex-wrap: wrap;
  gap: 8px 12px;
  color: var(--oms-text-muted);
  font-size: 13px;
}

.mobile-card__actions {
  justify-content: flex-end;
}

.operation-form {
  display: grid;
  gap: 16px;
}

.form-field {
  display: grid;
  gap: 8px;
  min-width: 0;
}

.field-error {
  margin: 0;
  color: var(--oms-danger);
  font-size: 12px;
}

.stock-preview {
  padding: 12px;
  background: var(--oms-bg-raised);
  border: 1px solid var(--oms-border-soft);
  border-radius: var(--oms-radius-md);
}

.dialog-actions {
  display: flex;
  justify-content: flex-end;
  gap: 8px;
  padding-top: 4px;
}

@media (max-width: 1040px) {
  .page-toolbar {
    align-items: flex-start;
    flex-direction: column;
  }

  .filter-bar--inventory,
  .filter-bar--flows {
    grid-template-columns: 1fr;
  }

  .filter-actions {
    justify-content: flex-start;
  }

  .metric-row {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }
}

@media (max-width: 760px) {
  .desktop-table-wrap {
    display: none;
  }

  .mobile-list {
    display: block;
  }

  .metric-row,
  .mobile-card__stock,
  .stock-preview {
    grid-template-columns: 1fr;
  }

  .list-summary {
    align-items: flex-start;
    flex-direction: column;
    padding: 12px 16px;
  }

  .pagination-row {
    justify-content: flex-start;
    overflow-x: auto;
  }
}
</style>

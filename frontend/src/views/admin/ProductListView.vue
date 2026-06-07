<script setup lang="ts">
import { computed, onMounted, reactive, ref } from 'vue'
import { MessagePlugin } from 'tdesign-vue-next'
import { AddIcon, DeleteIcon, EditIcon, RefreshIcon, SearchIcon, ViewListIcon } from 'tdesign-icons-vue-next'
import { createProduct, deleteProduct, listAdminProductsApi, updateProduct } from '@/api/products'
import type { PageResult, Product } from '@/api/types'
import { ApiBusinessError } from '@/api/types'
import { formatDateTime, formatMoney } from '@/utils/format'

const listState = reactive<PageResult<Product>>({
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

const searchKeyword = ref('')
const page = reactive({ current: 1, pageSize: 10 })

const dialogVisible = ref(false)
const dialogMode = ref<'create' | 'edit'>('create')
const editingProduct = ref<Product | null>(null)
const submitting = ref(false)
const confirmDelete = ref(false)
const activeProduct = ref<Product | null>(null)
const deleting = ref(false)

const form = reactive({
  name: '',
  price: 0,
  stock: 0,
  description: '',
})

const fieldError = reactive({
  name: '',
  price: '',
  stock: '',
  description: '',
})

const dialogTitle = computed(() => (dialogMode.value === 'create' ? '新增产品' : '编辑产品'))
const productRows = computed(() => (Array.isArray(listState.records) ? listState.records : []))

function updateRefreshTime() {
  const now = new Date()
  const pad = (v: number) => String(v).padStart(2, '0')
  lastRefreshAt.value = `${now.getFullYear()}-${pad(now.getMonth() + 1)}-${pad(now.getDate())} ${pad(now.getHours())}:${pad(now.getMinutes())}:${pad(now.getSeconds())}`
}

async function fetchProducts(options: { keepPage?: boolean } = {}) {
  if (!options.keepPage) page.current = 1

  loading.value = true
  loadError.value = ''

  try {
    const data = await listAdminProductsApi({
      page: page.current,
      size: page.pageSize,
      keyword: searchKeyword.value.trim() || undefined,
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
    const message = error instanceof Error ? error.message : '产品列表加载失败'
    loadError.value = message
    MessagePlugin.error(message)
  } finally {
    loading.value = false
  }
}

function clearErrors() {
  fieldError.name = ''
  fieldError.price = ''
  fieldError.stock = ''
  fieldError.description = ''
}

function validateForm(): boolean {
  clearErrors()
  let valid = true

  if (!form.name.trim()) {
    fieldError.name = '产品名称不能为空'
    valid = false
  }

  if (form.price < 0 || !Number.isFinite(form.price)) {
    fieldError.price = '单价必须为大于等于 0 的数字'
    valid = false
  }

  if (!Number.isInteger(form.stock) || form.stock < 0) {
    fieldError.stock = '库存必须为大于等于 0 的整数'
    valid = false
  }

  if (form.description.length > 500) {
    fieldError.description = '描述最多 500 个字符'
    valid = false
  }

  return valid
}

function openCreate() {
  dialogMode.value = 'create'
  editingProduct.value = null
  clearErrors()
  form.name = ''
  form.price = 0
  form.stock = 0
  form.description = ''
  dialogVisible.value = true
}

function openEdit(product: Product) {
  dialogMode.value = 'edit'
  editingProduct.value = product
  clearErrors()
  form.name = product.name
  form.price = product.price
  form.stock = product.stock
  form.description = product.description || ''
  dialogVisible.value = true
}

function openDelete(product: Product) {
  activeProduct.value = product
  confirmDelete.value = true
}

async function submitForm() {
  if (!validateForm()) return

  submitting.value = true

  try {
    if (dialogMode.value === 'create') {
      await createProduct({
        name: form.name.trim(),
        price: form.price,
        stock: form.stock,
        description: form.description.trim() || undefined,
      })
      MessagePlugin.success('产品创建成功')
    } else if (editingProduct.value) {
      await updateProduct(editingProduct.value.id, {
        name: form.name.trim(),
        price: form.price,
        stock: form.stock,
        description: form.description.trim() || undefined,
      })
      MessagePlugin.success('产品更新成功')
    }

    dialogVisible.value = false
    await fetchProducts()
  } catch (error) {
    if (error instanceof ApiBusinessError && error.code === 409) {
      MessagePlugin.warning(error.message)
    } else {
      const message = error instanceof Error ? error.message : '产品保存失败'
      MessagePlugin.error(message)
    }
  } finally {
    submitting.value = false
  }
}

async function runDelete() {
  if (!activeProduct.value) return

  deleting.value = true

  try {
    await deleteProduct(activeProduct.value.id)
    MessagePlugin.success('产品删除成功')
    confirmDelete.value = false

    if (productRows.value.length === 1 && page.current > 1) {
      page.current -= 1
    }

    await fetchProducts({ keepPage: true })
  } catch (error) {
    if (error instanceof ApiBusinessError && error.code === 409) {
      MessagePlugin.warning(error.message)
      confirmDelete.value = false
    } else {
      const message = error instanceof Error ? error.message : '删除失败'
      MessagePlugin.error(message)
    }
  } finally {
    deleting.value = false
  }
}

function onPageChange(pageInfo: { current: number; pageSize: number }) {
  page.current = pageInfo.current
  page.pageSize = pageInfo.pageSize
  fetchProducts({ keepPage: true })
}

function onSearch() {
  page.current = 1
  fetchProducts()
}

onMounted(() => {
  fetchProducts()
})
</script>

<template>
  <section class="admin-page">
    <div class="page-toolbar">
      <div>
        <h1>产品管理</h1>
        <p>维护系统中的产品信息，支持新增、编辑和删除。</p>
      </div>

      <div class="toolbar-actions">
        <t-button variant="outline" :loading="loading" @click="fetchProducts">
          <template #icon><RefreshIcon /></template>
          刷新
        </t-button>
        <t-button theme="primary" @click="openCreate">
          <template #icon><AddIcon /></template>
          新增产品
        </t-button>
      </div>
    </div>

    <div class="workspace">
      <form class="filter-bar" @submit.prevent="onSearch">
        <label class="filter-field" for="product-search">
          <span>产品名称</span>
          <t-input
            id="product-search"
            v-model="searchKeyword"
            clearable
            placeholder="请输入产品名称"
            @enter="onSearch"
          >
            <template #prefixIcon><SearchIcon /></template>
          </t-input>
        </label>

        <div class="filter-actions">
          <t-button theme="primary" type="submit" :loading="loading">搜索</t-button>
          <t-button variant="outline" @click="searchKeyword = ''; onSearch()">重置</t-button>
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
          <strong>产品列表加载失败</strong>
          <p>{{ loadError }}</p>
          <t-button theme="primary" @click="fetchProducts">重新加载</t-button>
        </div>

        <div v-else-if="!productRows.length" class="empty-state">
          <ViewListIcon class="empty-icon" />
          <strong>暂无产品</strong>
          <p>当前筛选条件下没有产品记录。</p>
          <t-button theme="primary" @click="openCreate">新增产品</t-button>
        </div>

        <template v-else>
          <div class="desktop-table-wrap">
            <table class="data-table">
              <thead>
                <tr>
                  <th>ID</th>
                  <th>名称</th>
                  <th class="align-right">单价</th>
                  <th class="align-center">库存</th>
                  <th>描述</th>
                  <th>创建时间</th>
                  <th class="align-right action-head">操作</th>
                </tr>
              </thead>
              <tbody>
                <tr v-for="product in productRows" :key="product.id">
                  <td class="number-text">{{ product.id }}</td>
                  <td class="cell-title">{{ product.name }}</td>
                  <td class="number-text align-right">{{ formatMoney(product.price) }}</td>
                  <td class="number-text align-center">{{ product.stock }}</td>
                  <td class="cell-desc" :title="product.description">{{ product.description || '-' }}</td>
                  <td class="number-text time-cell">{{ formatDateTime(product.createTime) }}</td>
                  <td class="row-actions">
                    <t-button variant="text" size="small" @click="openEdit(product)">
                      <template #icon><EditIcon /></template>
                      编辑
                    </t-button>
                    <t-button variant="text" theme="danger" size="small" @click="openDelete(product)">
                      <template #icon><DeleteIcon /></template>
                      删除
                    </t-button>
                  </td>
                </tr>
              </tbody>
            </table>
          </div>

          <div class="mobile-list">
            <article v-for="product in productRows" :key="product.id" class="mobile-card">
              <div class="mobile-card__head">
                <span class="number-text">#{{ product.id }}</span>
                <strong>{{ product.name }}</strong>
              </div>
              <div class="mobile-card__meta">
                <span class="money-text">{{ formatMoney(product.price) }}</span>
                <span>库存 <b class="number-text">{{ product.stock }}</b></span>
              </div>
              <p class="mobile-card__desc">{{ product.description || '-' }}</p>
              <div class="mobile-card__actions">
                <t-button variant="text" size="small" @click="openEdit(product)">编辑</t-button>
                <t-button variant="text" theme="danger" size="small" @click="openDelete(product)">删除</t-button>
              </div>
            </article>
          </div>
        </template>
      </div>

      <div v-if="listState.total > 0" class="pagination-row">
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

    <t-dialog
      v-model:visible="dialogVisible"
      attach="body"
      :header="dialogTitle"
      width="520px"
      :footer="false"
      destroy-on-close
    >
      <form class="product-form" @submit.prevent="submitForm">
        <div class="form-field">
          <label class="field-label" for="product-name">名称</label>
          <t-input id="product-name" v-model="form.name" placeholder="请输入产品名称" :maxlength="100" />
          <p v-if="fieldError.name" class="field-error">{{ fieldError.name }}</p>
        </div>

        <div class="form-row">
          <div class="form-field">
            <label class="field-label" for="product-price">单价</label>
            <t-input-number id="product-price" v-model="form.price" :min="0" :decimal-places="2" theme="row" />
            <p v-if="fieldError.price" class="field-error">{{ fieldError.price }}</p>
          </div>

          <div class="form-field">
            <label class="field-label" for="product-stock">库存</label>
            <t-input-number id="product-stock" v-model="form.stock" :min="0" :decimal-places="0" theme="row" />
            <p v-if="fieldError.stock" class="field-error">{{ fieldError.stock }}</p>
          </div>
        </div>

        <div class="form-field">
          <label class="field-label" for="product-desc">描述</label>
          <t-textarea
            id="product-desc"
            v-model="form.description"
            placeholder="请输入产品描述"
            :maxlength="500"
            show-limit-number
            :autosize="{ minRows: 3, maxRows: 5 }"
          />
          <p v-if="fieldError.description" class="field-error">{{ fieldError.description }}</p>
        </div>

        <div class="dialog-actions">
          <t-button variant="outline" @click="dialogVisible = false">取消</t-button>
          <t-button theme="primary" type="submit" :loading="submitting">保存</t-button>
        </div>
      </form>
    </t-dialog>

    <t-dialog
      v-model:visible="confirmDelete"
      attach="body"
      header="确认删除产品"
      width="420px"
      :confirm-btn="{ content: '删除', theme: 'danger', loading: deleting }"
      cancel-btn="取消"
      @confirm="runDelete"
    >
      <div class="confirm-body">
        <p>删除后数据不可恢复。若该产品已被订单引用，则无法删除。</p>
        <div v-if="activeProduct" class="confirm-summary">
          <strong>{{ activeProduct.name }}</strong>
          <span class="money-text">{{ formatMoney(activeProduct.price) }}</span>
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
  from { opacity: 0; transform: translateY(6px); }
  to { opacity: 1; transform: translateY(0); }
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

.filter-bar {
  display: grid;
  grid-template-columns: minmax(220px, 1fr) auto;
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

.data-table {
  width: 100%;
  min-width: 1100px;
  border-collapse: collapse;
  table-layout: fixed;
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

.data-table th:nth-child(1),
.data-table td:nth-child(1) {
  width: 72px;
}

.data-table th:nth-child(2),
.data-table td:nth-child(2) {
  width: 200px;
}

.data-table th:nth-child(3),
.data-table td:nth-child(3) {
  width: 110px;
}

.data-table th:nth-child(4),
.data-table td:nth-child(4) {
  width: 80px;
}

.data-table th:nth-child(5),
.data-table td:nth-child(5) {
  width: auto;
}

.data-table th:nth-child(6),
.data-table td:nth-child(6) {
  width: 170px;
}

.data-table th:nth-child(7),
.data-table td:nth-child(7) {
  width: 160px;
}

.align-right {
  text-align: right !important;
}

.align-center {
  text-align: center !important;
}

.cell-title {
  font-weight: 600;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.cell-desc {
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
  color: var(--oms-text-secondary);
}

.time-cell {
  font-size: 13px;
}

.row-actions {
  justify-content: flex-end;
  flex-wrap: nowrap;
  min-width: 160px;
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

.product-form {
  display: grid;
  gap: 18px;
  padding-top: 4px;
}

.form-field {
  display: grid;
  gap: 8px;
}

.field-label {
  color: var(--oms-text-secondary);
  font-size: 14px;
  font-weight: 600;
}

.field-error {
  margin: 0;
  color: var(--oms-danger);
  font-size: 13px;
}

.form-row {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 16px;
}

.dialog-actions {
  display: flex;
  justify-content: flex-end;
  gap: 12px;
  padding-top: 6px;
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

.mobile-list {
  display: none;
}

.mobile-card {
  display: grid;
  gap: 8px;
  padding: 12px;
  background: var(--oms-bg-surface);
  border: 1px solid var(--oms-border-soft);
  border-radius: var(--oms-radius-md);
}

.mobile-card__head,
.mobile-card__meta {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 10px;
}

.mobile-card__desc {
  margin: 0;
  color: var(--oms-text-muted);
  font-size: 13px;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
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

  .mobile-card__actions {
    flex-wrap: wrap;
  }

  .pagination-row {
    justify-content: flex-start;
  }
}
</style>

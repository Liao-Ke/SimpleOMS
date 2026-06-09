<script setup lang="ts">
import { computed, onMounted, reactive, ref } from 'vue'
import { MessagePlugin } from 'tdesign-vue-next'
import {
  AddIcon,
  CheckIcon,
  EditIcon,
  LocationIcon,
  RefreshIcon,
  SearchIcon,
  UserArrowRightIcon,
  ViewListIcon,
} from 'tdesign-icons-vue-next'
import {
  changeCustomerOwner,
  createCustomer,
  createCustomerAddress,
  getCustomer,
  listCustomers,
  setDefaultCustomerAddress,
  updateCustomer,
  updateCustomerAddress,
} from '@/api/customers'
import { listUsers } from '@/api/users'
import type {
  CustomerAddress,
  CustomerAddressPayload,
  CustomerDetail,
  CustomerPayload,
  CustomerRecord,
  CustomerStatus,
  PageResult,
  UserVO,
} from '@/api/types'
import { ApiBusinessError } from '@/api/types'
import { getUser, isAdmin } from '@/stores/auth'
import { formatDateTime } from '@/utils/format'

const admin = computed(() => isAdmin())
const currentUser = getUser()

const statusOptions = [
  { label: '正常', value: 'ACTIVE' },
  { label: '停用', value: 'DISABLED' },
] as const

const levelOptions = [
  { label: '普通', value: '普通' },
  { label: '重点', value: '重点' },
  { label: 'VIP', value: 'VIP' },
]

const listState = reactive<PageResult<CustomerRecord>>({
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
const page = reactive({ current: 1, pageSize: 10 })

const searchKeyword = ref('')
const searchOwnerUserId = ref<number | undefined>()
const searchLevel = ref('')
const searchStatus = ref<CustomerStatus | undefined>()
const searchRegion = ref('')

const ownerUsers = ref<UserVO[]>([])
const ownerLoading = ref(false)

const detailVisible = ref(false)
const detailLoading = ref(false)
const activeDetail = ref<CustomerDetail | null>(null)

const customerDialogVisible = ref(false)
const customerDialogMode = ref<'create' | 'edit'>('create')
const editingCustomer = ref<CustomerRecord | null>(null)
const customerSubmitting = ref(false)

interface CustomerForm {
  name: string
  contactName: string
  contactPhone: string
  level: string
  source: string
  region: string
  ownerUserId?: number
  status: CustomerStatus
  remark: string
}

const customerForm = reactive<CustomerForm>({
  name: '',
  contactName: '',
  contactPhone: '',
  level: '',
  source: '',
  region: '',
  ownerUserId: undefined,
  status: 'ACTIVE',
  remark: '',
})

const customerFieldError = reactive({
  name: '',
  contactName: '',
  contactPhone: '',
})

const ownerDialogVisible = ref(false)
const ownerSubmitting = ref(false)
const ownerTarget = ref<CustomerRecord | null>(null)

interface OwnerForm {
  ownerUserId?: number
  remark: string
}

const ownerForm = reactive<OwnerForm>({
  ownerUserId: undefined,
  remark: '',
})

const addressDialogVisible = ref(false)
const addressDialogMode = ref<'create' | 'edit'>('create')
const editingAddress = ref<CustomerAddress | null>(null)
const addressSubmitting = ref(false)
const addressForm = reactive({
  receiverName: '',
  receiverPhone: '',
  province: '',
  city: '',
  district: '',
  detailAddress: '',
  defaultFlag: false,
  remark: '',
})

const addressFieldError = reactive({
  receiverName: '',
  receiverPhone: '',
  detailAddress: '',
})

const customerRows = computed(() => (Array.isArray(listState.records) ? listState.records : []))
const ownerOptions = computed(() =>
  ownerUsers.value.map((user) => ({
    label: `${user.username} (${user.role === 'ADMIN' ? '管理员' : '普通用户'})`,
    value: user.id,
  }))
)

const customerDialogTitle = computed(() =>
  customerDialogMode.value === 'create' ? '新增客户' : '编辑客户'
)
const addressDialogTitle = computed(() =>
  addressDialogMode.value === 'create' ? '新增地址' : '编辑地址'
)

function updateRefreshTime() {
  const now = new Date()
  const pad = (v: number) => String(v).padStart(2, '0')
  lastRefreshAt.value = `${now.getFullYear()}-${pad(now.getMonth() + 1)}-${pad(now.getDate())} ${pad(now.getHours())}:${pad(now.getMinutes())}:${pad(now.getSeconds())}`
}

async function fetchOwners() {
  if (!admin.value || ownerLoading.value || ownerUsers.value.length) return

  ownerLoading.value = true
  try {
    const data = await listUsers({ page: 1, size: 100, enabled: true })
    ownerUsers.value = data.records
  } catch (error) {
    const message = error instanceof Error ? error.message : '负责人列表加载失败'
    MessagePlugin.warning(message)
  } finally {
    ownerLoading.value = false
  }
}

async function fetchCustomers(options: { keepPage?: boolean } = {}) {
  if (!options.keepPage) page.current = 1

  loading.value = true
  loadError.value = ''

  try {
    const data = await listCustomers({
      page: page.current,
      size: page.pageSize,
      keyword: searchKeyword.value.trim() || undefined,
      ownerUserId: admin.value ? searchOwnerUserId.value : undefined,
      level: searchLevel.value || undefined,
      status: searchStatus.value,
      region: searchRegion.value.trim() || undefined,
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
    const message = error instanceof Error ? error.message : '客户列表加载失败'
    loadError.value = message
    MessagePlugin.error(message)
  } finally {
    loading.value = false
  }
}

function onPageChange(pageInfo: { current: number; pageSize: number }) {
  page.current = pageInfo.current
  page.pageSize = pageInfo.pageSize
  fetchCustomers({ keepPage: true })
}

function onSearch() {
  page.current = 1
  fetchCustomers()
}

function resetSearch() {
  searchKeyword.value = ''
  searchOwnerUserId.value = undefined
  searchLevel.value = ''
  searchStatus.value = undefined
  searchRegion.value = ''
  onSearch()
}

async function openDetail(customer: CustomerRecord) {
  detailVisible.value = true
  detailLoading.value = true
  activeDetail.value = null
  try {
    activeDetail.value = await getCustomer(customer.id)
  } catch (error) {
    const message = error instanceof Error ? error.message : '客户详情加载失败'
    MessagePlugin.error(message)
    detailVisible.value = false
  } finally {
    detailLoading.value = false
  }
}

async function refreshActiveDetail() {
  if (!activeDetail.value) return
  activeDetail.value = await getCustomer(activeDetail.value.id)
}

function clearCustomerErrors() {
  customerFieldError.name = ''
  customerFieldError.contactName = ''
  customerFieldError.contactPhone = ''
}

function resetCustomerForm() {
  customerForm.name = ''
  customerForm.contactName = ''
  customerForm.contactPhone = ''
  customerForm.level = ''
  customerForm.source = ''
  customerForm.region = ''
  customerForm.ownerUserId = admin.value ? currentUser?.id : undefined
  customerForm.status = 'ACTIVE'
  customerForm.remark = ''
}

function validateCustomerForm() {
  clearCustomerErrors()
  let valid = true
  if (!customerForm.name.trim()) {
    customerFieldError.name = '客户名称不能为空'
    valid = false
  }
  if (!customerForm.contactName.trim()) {
    customerFieldError.contactName = '联系人不能为空'
    valid = false
  }
  if (!customerForm.contactPhone.trim()) {
    customerFieldError.contactPhone = '联系电话不能为空'
    valid = false
  }
  return valid
}

function openCreateCustomer() {
  customerDialogMode.value = 'create'
  editingCustomer.value = null
  clearCustomerErrors()
  resetCustomerForm()
  customerDialogVisible.value = true
  fetchOwners()
}

function openEditCustomer(customer: CustomerRecord) {
  customerDialogMode.value = 'edit'
  editingCustomer.value = customer
  clearCustomerErrors()
  customerForm.name = customer.name
  customerForm.contactName = customer.contactName
  customerForm.contactPhone = customer.contactPhone
  customerForm.level = customer.level || ''
  customerForm.source = customer.source || ''
  customerForm.region = customer.region || ''
  customerForm.ownerUserId = customer.ownerUserId
  customerForm.status = customer.status
  customerForm.remark = customer.remark || ''
  customerDialogVisible.value = true
  fetchOwners()
}

function buildCustomerPayload(): CustomerPayload {
  return {
    name: customerForm.name.trim(),
    contactName: customerForm.contactName.trim(),
    contactPhone: customerForm.contactPhone.trim(),
    level: customerForm.level || undefined,
    source: customerForm.source.trim() || undefined,
    region: customerForm.region.trim() || undefined,
    ownerUserId: admin.value ? customerForm.ownerUserId : undefined,
    status: customerForm.status,
    remark: customerForm.remark.trim() || undefined,
  }
}

async function submitCustomer() {
  if (!validateCustomerForm()) return

  customerSubmitting.value = true
  try {
    if (customerDialogMode.value === 'create') {
      const detail = await createCustomer(buildCustomerPayload())
      MessagePlugin.success('客户创建成功')
      customerDialogVisible.value = false
      await fetchCustomers()
      activeDetail.value = detail
      detailVisible.value = true
    } else if (editingCustomer.value) {
      const detail = await updateCustomer(editingCustomer.value.id, buildCustomerPayload())
      MessagePlugin.success('客户更新成功')
      customerDialogVisible.value = false
      await fetchCustomers({ keepPage: true })
      if (activeDetail.value?.id === detail.id) {
        activeDetail.value = detail
      }
    }
  } catch (error) {
    if (error instanceof ApiBusinessError && [403, 409].includes(error.code)) {
      MessagePlugin.warning(error.message)
    } else {
      const message = error instanceof Error ? error.message : '客户保存失败'
      MessagePlugin.error(message)
    }
  } finally {
    customerSubmitting.value = false
  }
}

function openOwnerDialog(customer: CustomerRecord) {
  ownerTarget.value = customer
  ownerForm.ownerUserId = customer.ownerUserId
  ownerForm.remark = ''
  ownerDialogVisible.value = true
  fetchOwners()
}

async function submitOwner() {
  if (!ownerTarget.value || !ownerForm.ownerUserId) {
    MessagePlugin.warning('请选择负责人')
    return
  }

  ownerSubmitting.value = true
  try {
    await changeCustomerOwner(ownerTarget.value.id, {
      ownerUserId: ownerForm.ownerUserId,
      remark: ownerForm.remark.trim() || undefined,
    })
    MessagePlugin.success('负责人已更新')
    ownerDialogVisible.value = false
    await fetchCustomers({ keepPage: true })
    if (activeDetail.value?.id === ownerTarget.value.id) {
      await refreshActiveDetail()
    }
  } catch (error) {
    const message = error instanceof Error ? error.message : '负责人更新失败'
    MessagePlugin.error(message)
  } finally {
    ownerSubmitting.value = false
  }
}

function clearAddressErrors() {
  addressFieldError.receiverName = ''
  addressFieldError.receiverPhone = ''
  addressFieldError.detailAddress = ''
}

function resetAddressForm() {
  addressForm.receiverName = ''
  addressForm.receiverPhone = ''
  addressForm.province = ''
  addressForm.city = ''
  addressForm.district = ''
  addressForm.detailAddress = ''
  addressForm.defaultFlag = !activeDetail.value?.addresses.length
  addressForm.remark = ''
}

function validateAddressForm() {
  clearAddressErrors()
  let valid = true
  if (!addressForm.receiverName.trim()) {
    addressFieldError.receiverName = '收货人不能为空'
    valid = false
  }
  if (!addressForm.receiverPhone.trim()) {
    addressFieldError.receiverPhone = '收货电话不能为空'
    valid = false
  }
  if (!addressForm.detailAddress.trim()) {
    addressFieldError.detailAddress = '详细地址不能为空'
    valid = false
  }
  return valid
}

function openCreateAddress() {
  if (!activeDetail.value) return
  addressDialogMode.value = 'create'
  editingAddress.value = null
  clearAddressErrors()
  resetAddressForm()
  addressDialogVisible.value = true
}

function openEditAddress(address: CustomerAddress) {
  addressDialogMode.value = 'edit'
  editingAddress.value = address
  clearAddressErrors()
  addressForm.receiverName = address.receiverName
  addressForm.receiverPhone = address.receiverPhone
  addressForm.province = address.province || ''
  addressForm.city = address.city || ''
  addressForm.district = address.district || ''
  addressForm.detailAddress = address.detailAddress
  addressForm.defaultFlag = address.defaultFlag
  addressForm.remark = address.remark || ''
  addressDialogVisible.value = true
}

function buildAddressPayload(): CustomerAddressPayload {
  return {
    receiverName: addressForm.receiverName.trim(),
    receiverPhone: addressForm.receiverPhone.trim(),
    province: addressForm.province.trim() || undefined,
    city: addressForm.city.trim() || undefined,
    district: addressForm.district.trim() || undefined,
    detailAddress: addressForm.detailAddress.trim(),
    defaultFlag: addressForm.defaultFlag,
    remark: addressForm.remark.trim() || undefined,
  }
}

async function submitAddress() {
  if (!activeDetail.value || !validateAddressForm()) return

  addressSubmitting.value = true
  try {
    if (addressDialogMode.value === 'create') {
      await createCustomerAddress(activeDetail.value.id, buildAddressPayload())
      MessagePlugin.success('地址创建成功')
    } else if (editingAddress.value) {
      await updateCustomerAddress(
        activeDetail.value.id,
        editingAddress.value.id,
        buildAddressPayload()
      )
      MessagePlugin.success('地址更新成功')
    }
    addressDialogVisible.value = false
    await refreshActiveDetail()
  } catch (error) {
    const message = error instanceof Error ? error.message : '地址保存失败'
    MessagePlugin.error(message)
  } finally {
    addressSubmitting.value = false
  }
}

async function setDefaultAddress(address: CustomerAddress) {
  if (!activeDetail.value || address.defaultFlag) return

  try {
    await setDefaultCustomerAddress(activeDetail.value.id, address.id)
    MessagePlugin.success('默认地址已更新')
    await refreshActiveDetail()
  } catch (error) {
    const message = error instanceof Error ? error.message : '默认地址更新失败'
    MessagePlugin.error(message)
  }
}

function statusTheme(status: CustomerStatus) {
  return status === 'ACTIVE' ? 'success' : 'danger'
}

function ownerLogText(actionType: string) {
  return actionType === 'ASSIGN' ? '分配负责人' : '转移负责人'
}

onMounted(() => {
  fetchCustomers()
  fetchOwners()
})
</script>

<template>
  <section class="customer-page">
    <div class="page-toolbar">
      <div>
        <h1>客户管理</h1>
        <p>维护客户资料、收货地址和负责人归属。</p>
      </div>

      <div class="toolbar-actions">
        <t-button variant="outline" :loading="loading" @click="fetchCustomers({ keepPage: true })">
          <template #icon><RefreshIcon /></template>
          刷新
        </t-button>
        <t-button theme="primary" @click="openCreateCustomer">
          <template #icon><AddIcon /></template>
          新增客户
        </t-button>
      </div>
    </div>

    <div class="workspace">
      <form class="filter-bar" @submit.prevent="onSearch">
        <label class="filter-field" for="customer-keyword">
          <span>客户关键词</span>
          <t-input
            id="customer-keyword"
            v-model="searchKeyword"
            clearable
            placeholder="名称、编号、联系人或电话"
            @enter="onSearch"
          >
            <template #prefixIcon><SearchIcon /></template>
          </t-input>
        </label>

        <label v-if="admin" class="filter-field" for="customer-owner">
          <span>负责人</span>
          <t-select
            id="customer-owner"
            v-model="searchOwnerUserId"
            clearable
            filterable
            :loading="ownerLoading"
            :options="ownerOptions"
            placeholder="全部负责人"
          />
        </label>

        <label class="filter-field" for="customer-status">
          <span>状态</span>
          <t-select
            id="customer-status"
            v-model="searchStatus"
            clearable
            :options="statusOptions"
            placeholder="全部状态"
          />
        </label>

        <label class="filter-field" for="customer-level">
          <span>等级</span>
          <t-select
            id="customer-level"
            v-model="searchLevel"
            clearable
            :options="levelOptions"
            placeholder="全部等级"
          />
        </label>

        <label class="filter-field" for="customer-region">
          <span>地区</span>
          <t-input
            id="customer-region"
            v-model="searchRegion"
            clearable
            placeholder="省市或区域"
            @enter="onSearch"
          />
        </label>

        <div class="filter-actions">
          <t-button theme="primary" type="submit" :loading="loading">搜索</t-button>
          <t-button variant="outline" @click="resetSearch">重置</t-button>
        </div>
      </form>

      <div class="list-summary">
        <div>
          <strong class="number-text">共 {{ listState.total }} 位客户</strong>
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
          <strong>客户列表加载失败</strong>
          <p>{{ loadError }}</p>
          <t-button theme="primary" @click="fetchCustomers">重新加载</t-button>
        </div>

        <div v-else-if="!customerRows.length" class="empty-state">
          <ViewListIcon class="empty-icon" />
          <strong>暂无客户</strong>
          <p>当前筛选条件下没有客户记录。</p>
          <t-button theme="primary" @click="openCreateCustomer">新增客户</t-button>
        </div>

        <template v-else>
          <div class="desktop-table-wrap">
            <table class="data-table">
              <thead>
                <tr>
                  <th>客户编号</th>
                  <th>客户</th>
                  <th>联系人</th>
                  <th>负责人</th>
                  <th>等级/地区</th>
                  <th>状态</th>
                  <th>创建时间</th>
                  <th class="align-right action-head">操作</th>
                </tr>
              </thead>
              <tbody>
                <tr v-for="customer in customerRows" :key="customer.id">
                  <td class="number-text">{{ customer.customerNo }}</td>
                  <td>
                    <button class="table-link" type="button" @click="openDetail(customer)">
                      {{ customer.name }}
                    </button>
                    <p class="cell-subtext">{{ customer.source || '未记录来源' }}</p>
                  </td>
                  <td>
                    <strong>{{ customer.contactName }}</strong>
                    <p class="cell-subtext">{{ customer.contactPhone }}</p>
                  </td>
                  <td>{{ customer.ownerUsername }}</td>
                  <td>
                    <span>{{ customer.level || '普通' }}</span>
                    <p class="cell-subtext">{{ customer.region || '未记录地区' }}</p>
                  </td>
                  <td>
                    <t-tag :theme="statusTheme(customer.status)" variant="light">
                      {{ customer.statusText }}
                    </t-tag>
                  </td>
                  <td class="number-text time-cell">{{ formatDateTime(customer.createTime) }}</td>
                  <td class="row-actions">
                    <t-button variant="text" size="small" @click="openDetail(customer)">
                      查看
                    </t-button>
                    <t-button variant="text" size="small" @click="openEditCustomer(customer)">
                      <template #icon><EditIcon /></template>
                      编辑
                    </t-button>
                    <t-button
                      v-if="admin"
                      variant="text"
                      size="small"
                      @click="openOwnerDialog(customer)"
                    >
                      <template #icon><UserArrowRightIcon /></template>
                      负责人
                    </t-button>
                  </td>
                </tr>
              </tbody>
            </table>
          </div>

          <div class="mobile-list">
            <article v-for="customer in customerRows" :key="customer.id" class="mobile-card">
              <div class="mobile-card__head">
                <span class="number-text">{{ customer.customerNo }}</span>
                <t-tag :theme="statusTheme(customer.status)" variant="light">{{
                  customer.statusText
                }}</t-tag>
              </div>
              <strong>{{ customer.name }}</strong>
              <div class="mobile-card__meta">
                <span>{{ customer.contactName }} / {{ customer.contactPhone }}</span>
                <span>负责人 {{ customer.ownerUsername }}</span>
              </div>
              <p>{{ customer.region || '未记录地区' }} · {{ customer.level || '普通' }}</p>
              <div class="mobile-card__actions">
                <t-button variant="text" size="small" @click="openDetail(customer)">查看</t-button>
                <t-button variant="text" size="small" @click="openEditCustomer(customer)"
                  >编辑</t-button
                >
                <t-button
                  v-if="admin"
                  variant="text"
                  size="small"
                  @click="openOwnerDialog(customer)"
                  >负责人</t-button
                >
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

    <t-drawer
      v-model:visible="detailVisible"
      attach="body"
      size="720px"
      header="客户详情"
      destroy-on-close
    >
      <div v-if="detailLoading" class="drawer-loading">
        <t-skeleton theme="paragraph" />
        <t-skeleton theme="paragraph" />
      </div>

      <div v-else-if="activeDetail" class="detail-panel">
        <div class="detail-head">
          <div>
            <p class="number-text">{{ activeDetail.customerNo }}</p>
            <h2>{{ activeDetail.name }}</h2>
            <span>{{ activeDetail.contactName }} / {{ activeDetail.contactPhone }}</span>
          </div>
          <t-tag :theme="statusTheme(activeDetail.status)" variant="light">{{
            activeDetail.statusText
          }}</t-tag>
        </div>

        <div class="detail-actions">
          <t-button variant="outline" @click="openEditCustomer(activeDetail)">
            <template #icon><EditIcon /></template>
            编辑资料
          </t-button>
          <t-button v-if="admin" variant="outline" @click="openOwnerDialog(activeDetail)">
            <template #icon><UserArrowRightIcon /></template>
            转移负责人
          </t-button>
          <t-button theme="primary" @click="openCreateAddress">
            <template #icon><AddIcon /></template>
            新增地址
          </t-button>
        </div>

        <section class="detail-section">
          <h3>基础信息</h3>
          <dl class="info-grid">
            <div>
              <dt>负责人</dt>
              <dd>{{ activeDetail.ownerUsername }}</dd>
            </div>
            <div>
              <dt>等级</dt>
              <dd>{{ activeDetail.level || '普通' }}</dd>
            </div>
            <div>
              <dt>来源</dt>
              <dd>{{ activeDetail.source || '-' }}</dd>
            </div>
            <div>
              <dt>地区</dt>
              <dd>{{ activeDetail.region || '-' }}</dd>
            </div>
            <div class="info-grid__wide">
              <dt>备注</dt>
              <dd>{{ activeDetail.remark || '-' }}</dd>
            </div>
          </dl>
        </section>

        <section class="detail-section">
          <div class="section-head">
            <h3>客户地址</h3>
            <span>{{ activeDetail.addresses.length }} 条</span>
          </div>

          <div v-if="!activeDetail.addresses.length" class="inline-empty">
            <LocationIcon />
            <span>尚未维护收货地址</span>
          </div>

          <div v-else class="address-list">
            <article
              v-for="address in activeDetail.addresses"
              :key="address.id"
              class="address-item"
            >
              <div>
                <div class="address-title">
                  <strong>{{ address.receiverName }}</strong>
                  <span>{{ address.receiverPhone }}</span>
                  <t-tag v-if="address.defaultFlag" theme="success" variant="light">默认</t-tag>
                </div>
                <p>
                  {{
                    [address.province, address.city, address.district, address.detailAddress]
                      .filter(Boolean)
                      .join(' ')
                  }}
                </p>
                <small v-if="address.remark">{{ address.remark }}</small>
              </div>
              <div class="address-actions">
                <t-button variant="text" size="small" @click="openEditAddress(address)"
                  >编辑</t-button
                >
                <t-button
                  v-if="!address.defaultFlag"
                  variant="text"
                  size="small"
                  @click="setDefaultAddress(address)"
                >
                  <template #icon><CheckIcon /></template>
                  设默认
                </t-button>
              </div>
            </article>
          </div>
        </section>

        <section class="detail-section">
          <div class="section-head">
            <h3>负责人历史</h3>
            <span>{{ activeDetail.ownerLogs.length }} 条</span>
          </div>

          <div v-if="!activeDetail.ownerLogs.length" class="inline-empty">
            <UserArrowRightIcon />
            <span>尚无负责人变更记录</span>
          </div>

          <ol v-else class="owner-timeline">
            <li v-for="log in activeDetail.ownerLogs" :key="log.id">
              <strong>{{ ownerLogText(log.actionType) }}</strong>
              <p>
                {{ log.fromOwnerUsername || '未分配' }}
                <span>到</span>
                {{ log.toOwnerUsername }}
              </p>
              <small
                >{{ formatDateTime(log.createTime) }} · 操作人 {{ log.operatorUsername }}</small
              >
              <small v-if="log.remark">{{ log.remark }}</small>
            </li>
          </ol>
        </section>
      </div>
    </t-drawer>

    <t-dialog
      v-model:visible="customerDialogVisible"
      attach="body"
      :header="customerDialogTitle"
      width="640px"
      :footer="false"
      destroy-on-close
    >
      <form class="entity-form" @submit.prevent="submitCustomer">
        <div class="form-row">
          <div class="form-field">
            <label class="field-label" for="customer-name">客户名称</label>
            <t-input
              id="customer-name"
              v-model="customerForm.name"
              :maxlength="100"
              placeholder="请输入客户名称"
            />
            <p v-if="customerFieldError.name" class="field-error">{{ customerFieldError.name }}</p>
          </div>
          <div class="form-field">
            <label class="field-label" for="customer-status-form">状态</label>
            <t-select
              id="customer-status-form"
              v-model="customerForm.status"
              :options="statusOptions"
            />
          </div>
        </div>

        <div class="form-row">
          <div class="form-field">
            <label class="field-label" for="customer-contact">联系人</label>
            <t-input
              id="customer-contact"
              v-model="customerForm.contactName"
              :maxlength="50"
              placeholder="请输入联系人"
            />
            <p v-if="customerFieldError.contactName" class="field-error">
              {{ customerFieldError.contactName }}
            </p>
          </div>
          <div class="form-field">
            <label class="field-label" for="customer-phone">联系电话</label>
            <t-input
              id="customer-phone"
              v-model="customerForm.contactPhone"
              :maxlength="30"
              placeholder="请输入联系电话"
            />
            <p v-if="customerFieldError.contactPhone" class="field-error">
              {{ customerFieldError.contactPhone }}
            </p>
          </div>
        </div>

        <div class="form-row">
          <div class="form-field">
            <label class="field-label" for="customer-level-form">等级</label>
            <t-select
              id="customer-level-form"
              v-model="customerForm.level"
              clearable
              :options="levelOptions"
              placeholder="请选择等级"
            />
          </div>
          <div class="form-field">
            <label class="field-label" for="customer-source">来源</label>
            <t-input
              id="customer-source"
              v-model="customerForm.source"
              :maxlength="50"
              placeholder="线索、展会、转介绍等"
            />
          </div>
        </div>

        <div class="form-row">
          <div class="form-field">
            <label class="field-label" for="customer-region-form">地区</label>
            <t-input
              id="customer-region-form"
              v-model="customerForm.region"
              :maxlength="100"
              placeholder="省市或业务区域"
            />
          </div>
          <div v-if="admin" class="form-field">
            <label class="field-label" for="customer-owner-form">负责人</label>
            <t-select
              id="customer-owner-form"
              v-model="customerForm.ownerUserId"
              filterable
              clearable
              :loading="ownerLoading"
              :options="ownerOptions"
              placeholder="默认当前管理员"
            />
          </div>
        </div>

        <div class="form-field">
          <label class="field-label" for="customer-remark">备注</label>
          <t-textarea
            id="customer-remark"
            v-model="customerForm.remark"
            :maxlength="500"
            show-limit-number
            :autosize="{ minRows: 3, maxRows: 5 }"
            placeholder="记录客户偏好、跟进重点或风险提示"
          />
        </div>

        <div class="dialog-actions">
          <t-button variant="outline" @click="customerDialogVisible = false">取消</t-button>
          <t-button theme="primary" type="submit" :loading="customerSubmitting">保存</t-button>
        </div>
      </form>
    </t-dialog>

    <t-dialog
      v-model:visible="ownerDialogVisible"
      attach="body"
      header="转移负责人"
      width="480px"
      :footer="false"
      destroy-on-close
    >
      <form class="entity-form" @submit.prevent="submitOwner">
        <div class="owner-summary" v-if="ownerTarget">
          <strong>{{ ownerTarget.name }}</strong>
          <span>当前负责人：{{ ownerTarget.ownerUsername }}</span>
        </div>

        <div class="form-field">
          <label class="field-label" for="owner-select">新负责人</label>
          <t-select
            id="owner-select"
            v-model="ownerForm.ownerUserId"
            filterable
            :loading="ownerLoading"
            :options="ownerOptions"
            placeholder="请选择负责人"
          />
        </div>

        <div class="form-field">
          <label class="field-label" for="owner-remark">备注</label>
          <t-textarea
            id="owner-remark"
            v-model="ownerForm.remark"
            :maxlength="255"
            show-limit-number
            :autosize="{ minRows: 3, maxRows: 4 }"
            placeholder="填写转移原因"
          />
        </div>

        <div class="dialog-actions">
          <t-button variant="outline" @click="ownerDialogVisible = false">取消</t-button>
          <t-button theme="primary" type="submit" :loading="ownerSubmitting">保存</t-button>
        </div>
      </form>
    </t-dialog>

    <t-dialog
      v-model:visible="addressDialogVisible"
      attach="body"
      :header="addressDialogTitle"
      width="600px"
      :footer="false"
      destroy-on-close
    >
      <form class="entity-form" @submit.prevent="submitAddress">
        <div class="form-row">
          <div class="form-field">
            <label class="field-label" for="address-receiver">收货人</label>
            <t-input
              id="address-receiver"
              v-model="addressForm.receiverName"
              :maxlength="50"
              placeholder="请输入收货人"
            />
            <p v-if="addressFieldError.receiverName" class="field-error">
              {{ addressFieldError.receiverName }}
            </p>
          </div>
          <div class="form-field">
            <label class="field-label" for="address-phone">收货电话</label>
            <t-input
              id="address-phone"
              v-model="addressForm.receiverPhone"
              :maxlength="30"
              placeholder="请输入收货电话"
            />
            <p v-if="addressFieldError.receiverPhone" class="field-error">
              {{ addressFieldError.receiverPhone }}
            </p>
          </div>
        </div>

        <div class="form-row form-row--thirds">
          <div class="form-field">
            <label class="field-label" for="address-province">省份</label>
            <t-input
              id="address-province"
              v-model="addressForm.province"
              :maxlength="50"
              placeholder="省份"
            />
          </div>
          <div class="form-field">
            <label class="field-label" for="address-city">城市</label>
            <t-input
              id="address-city"
              v-model="addressForm.city"
              :maxlength="50"
              placeholder="城市"
            />
          </div>
          <div class="form-field">
            <label class="field-label" for="address-district">区县</label>
            <t-input
              id="address-district"
              v-model="addressForm.district"
              :maxlength="50"
              placeholder="区县"
            />
          </div>
        </div>

        <div class="form-field">
          <label class="field-label" for="address-detail">详细地址</label>
          <t-input
            id="address-detail"
            v-model="addressForm.detailAddress"
            :maxlength="255"
            placeholder="街道、门牌号、楼层等"
          />
          <p v-if="addressFieldError.detailAddress" class="field-error">
            {{ addressFieldError.detailAddress }}
          </p>
        </div>

        <div class="form-field">
          <label class="field-label" for="address-remark">地址备注</label>
          <t-textarea
            id="address-remark"
            v-model="addressForm.remark"
            :maxlength="255"
            show-limit-number
            :autosize="{ minRows: 2, maxRows: 4 }"
            placeholder="配送偏好或特殊说明"
          />
        </div>

        <label class="switch-row">
          <span>设为默认地址</span>
          <t-switch v-model="addressForm.defaultFlag" />
        </label>

        <div class="dialog-actions">
          <t-button variant="outline" @click="addressDialogVisible = false">取消</t-button>
          <t-button theme="primary" type="submit" :loading="addressSubmitting">保存</t-button>
        </div>
      </form>
    </t-dialog>
  </section>
</template>

<style scoped>
.customer-page {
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
.mobile-card__actions,
.detail-actions,
.address-actions,
.dialog-actions {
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
  grid-template-columns: minmax(220px, 1.2fr) repeat(4, minmax(150px, 0.8fr)) auto;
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

.filter-field span,
.field-label {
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
  min-width: 1180px;
  border-collapse: collapse;
  table-layout: fixed;
}

.data-table th,
.data-table td {
  height: 56px;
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
  width: 188px;
}

.data-table th:nth-child(2),
.data-table td:nth-child(2) {
  width: 210px;
}

.data-table th:nth-child(3),
.data-table td:nth-child(3) {
  width: 170px;
}

.data-table th:nth-child(4),
.data-table td:nth-child(4),
.data-table th:nth-child(5),
.data-table td:nth-child(5) {
  width: 130px;
}

.data-table th:nth-child(6),
.data-table td:nth-child(6) {
  width: 92px;
}

.data-table th:nth-child(7),
.data-table td:nth-child(7) {
  width: 170px;
}

.data-table th:nth-child(8),
.data-table td:nth-child(8) {
  width: 210px;
}

.align-right,
.row-actions {
  text-align: right;
  justify-content: flex-end;
}

.action-head {
  padding-right: 18px;
}

.number-text {
  font-family: var(--oms-font-number);
  font-variant-numeric: tabular-nums;
}

.time-cell {
  color: var(--oms-text-secondary);
  font-size: 13px;
}

.table-link {
  display: block;
  max-width: 100%;
  padding: 0;
  color: var(--oms-brand);
  font: inherit;
  font-weight: 700;
  text-align: left;
  background: transparent;
  border: 0;
  cursor: pointer;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.table-link:hover {
  color: #0a4d3d;
  text-decoration: underline;
}

.cell-subtext {
  margin: 4px 0 0;
  color: var(--oms-text-muted);
  font-size: 12px;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.empty-state {
  min-height: 360px;
  display: grid;
  place-items: center;
  align-content: center;
  gap: 10px;
  color: var(--oms-text-secondary);
  text-align: center;
}

.empty-state strong {
  color: var(--oms-text-primary);
  font-size: 18px;
}

.empty-state p {
  margin: 0;
}

.empty-icon {
  width: 36px;
  height: 36px;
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
  gap: 8px;
  padding: 14px 16px;
  border-bottom: 1px solid var(--oms-border-soft);
}

.mobile-card__head,
.mobile-card__meta {
  display: flex;
  justify-content: space-between;
  gap: 12px;
  color: var(--oms-text-secondary);
}

.mobile-card p {
  margin: 0;
  color: var(--oms-text-muted);
}

.drawer-loading {
  display: grid;
  gap: 18px;
  padding: 16px 0;
}

.detail-panel {
  display: grid;
  gap: 18px;
}

.detail-head {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 16px;
  padding-bottom: 16px;
  border-bottom: 1px solid var(--oms-border-soft);
}

.detail-head p,
.detail-head h2 {
  margin: 0;
}

.detail-head h2 {
  margin-top: 4px;
  font-size: 24px;
}

.detail-head span {
  display: block;
  margin-top: 8px;
  color: var(--oms-text-secondary);
}

.detail-actions {
  flex-wrap: wrap;
}

.detail-section {
  display: grid;
  gap: 12px;
}

.detail-section h3 {
  margin: 0;
  font-size: 16px;
}

.section-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
}

.section-head span {
  color: var(--oms-text-muted);
  font-size: 13px;
}

.info-grid {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 12px;
  margin: 0;
}

.info-grid div {
  min-width: 0;
  padding: 12px;
  background: var(--oms-bg-raised);
  border: 1px solid var(--oms-border-soft);
  border-radius: var(--oms-radius-sm);
}

.info-grid__wide {
  grid-column: 1 / -1;
}

.info-grid dt {
  color: var(--oms-text-muted);
  font-size: 12px;
}

.info-grid dd {
  margin: 6px 0 0;
  color: var(--oms-text-primary);
  overflow-wrap: anywhere;
}

.inline-empty {
  display: flex;
  align-items: center;
  gap: 8px;
  min-height: 56px;
  padding: 0 12px;
  color: var(--oms-text-muted);
  background: var(--oms-bg-raised);
  border: 1px dashed var(--oms-border-soft);
  border-radius: var(--oms-radius-sm);
}

.address-list {
  display: grid;
  gap: 10px;
}

.address-item {
  display: grid;
  grid-template-columns: minmax(0, 1fr) auto;
  gap: 12px;
  padding: 12px;
  background: var(--oms-bg-surface);
  border: 1px solid var(--oms-border-soft);
  border-radius: var(--oms-radius-sm);
}

.address-title {
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: 8px;
}

.address-item p,
.address-item small {
  display: block;
  margin: 6px 0 0;
  color: var(--oms-text-secondary);
  overflow-wrap: anywhere;
}

.owner-timeline {
  display: grid;
  gap: 10px;
  margin: 0;
  padding: 0;
  list-style: none;
}

.owner-timeline li {
  padding: 12px;
  background: var(--oms-bg-raised);
  border: 1px solid var(--oms-border-soft);
  border-radius: var(--oms-radius-sm);
}

.owner-timeline p {
  margin: 6px 0;
}

.owner-timeline span {
  color: var(--oms-text-muted);
}

.owner-timeline small {
  display: block;
  color: var(--oms-text-muted);
}

.entity-form {
  display: grid;
  gap: 16px;
}

.form-row {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 14px;
}

.form-row--thirds {
  grid-template-columns: repeat(3, minmax(0, 1fr));
}

.form-field {
  display: grid;
  gap: 8px;
  min-width: 0;
}

.field-error {
  margin: 0;
  color: #d54941;
  font-size: 12px;
}

.dialog-actions {
  justify-content: flex-end;
  padding-top: 4px;
}

.owner-summary {
  display: grid;
  gap: 6px;
  padding: 12px;
  background: var(--oms-bg-raised);
  border: 1px solid var(--oms-border-soft);
  border-radius: var(--oms-radius-sm);
}

.owner-summary span {
  color: var(--oms-text-secondary);
}

.switch-row {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  min-height: 40px;
  color: var(--oms-text-secondary);
  font-weight: 600;
}

@media (max-width: 1280px) {
  .filter-bar {
    grid-template-columns: repeat(3, minmax(0, 1fr));
  }

  .filter-actions {
    grid-column: 1 / -1;
    justify-content: flex-start;
  }
}

@media (max-width: 820px) {
  .page-toolbar {
    align-items: stretch;
    flex-direction: column;
  }

  .toolbar-actions {
    justify-content: flex-start;
  }

  .filter-bar {
    grid-template-columns: 1fr;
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
    display: block;
  }

  .pagination-row {
    justify-content: flex-start;
    overflow-x: auto;
  }

  .form-row,
  .form-row--thirds,
  .info-grid,
  .address-item {
    grid-template-columns: 1fr;
  }

  .row-actions,
  .address-actions,
  .dialog-actions {
    justify-content: flex-start;
  }
}
</style>

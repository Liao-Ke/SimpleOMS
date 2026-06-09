<script setup lang="ts">
import { computed, onMounted, reactive, ref } from 'vue'
import { MessagePlugin } from 'tdesign-vue-next'
import { AddIcon, RefreshIcon, SearchIcon, UserIcon } from 'tdesign-icons-vue-next'
import {
  createUser,
  listUsers,
  resetPassword,
  updateUserEnabled,
  updateUserRole,
} from '@/api/users'
import type { PageResult, UserRole, UserVO } from '@/api/types'
import { ApiBusinessError } from '@/api/types'
import { getUser } from '@/stores/auth'
import { formatDateTime } from '@/utils/format'

const currentUser = getUser()
const currentUserId = currentUser?.id

const listState = reactive<PageResult<UserVO>>({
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

const searchUsername = ref('')
const page = reactive({ current: 1, pageSize: 10 })

const createVisible = ref(false)
const creating = ref(false)

interface CreateForm {
  username: string
  password: string
  role: UserRole
}

const createForm = reactive<CreateForm>({
  username: '',
  password: '',
  role: 'USER',
})

const createFieldError = reactive({
  username: '',
  password: '',
})

const roleUpdating = ref<Record<number, boolean>>({})

const passwordVisible = ref(false)
const passwordUserId = ref<number | null>(null)
const newPassword = ref('')
const resetting = ref(false)

const roleOptions = [
  { label: '管理员 (ADMIN)', value: 'ADMIN' },
  { label: '普通用户 (USER)', value: 'USER' },
]

const userRows = computed(() => (Array.isArray(listState.records) ? listState.records : []))

function updateRefreshTime() {
  const now = new Date()
  const pad = (v: number) => String(v).padStart(2, '0')
  lastRefreshAt.value = `${now.getFullYear()}-${pad(now.getMonth() + 1)}-${pad(now.getDate())} ${pad(now.getHours())}:${pad(now.getMinutes())}:${pad(now.getSeconds())}`
}

async function fetchUsers(options: { keepPage?: boolean } = {}) {
  if (!options.keepPage) page.current = 1

  loading.value = true
  loadError.value = ''

  try {
    const data = await listUsers({
      page: page.current,
      size: page.pageSize,
      username: searchUsername.value.trim() || undefined,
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
    const message = error instanceof Error ? error.message : '用户列表加载失败'
    loadError.value = message
    MessagePlugin.error(message)
  } finally {
    loading.value = false
  }
}

function onPageChange(pageInfo: { current: number; pageSize: number }) {
  page.current = pageInfo.current
  page.pageSize = pageInfo.pageSize
  fetchUsers({ keepPage: true })
}

function onSearch() {
  page.current = 1
  fetchUsers()
}

function resetSearch() {
  searchUsername.value = ''
  onSearch()
}

function clearCreateErrors() {
  createFieldError.username = ''
  createFieldError.password = ''
}

function validateCreateForm(): boolean {
  clearCreateErrors()
  let valid = true

  if (!createForm.username.trim()) {
    createFieldError.username = '用户名不能为空'
    valid = false
  } else if (createForm.username.trim().length < 3) {
    createFieldError.username = '用户名至少 3 个字符'
    valid = false
  }

  if (!createForm.password) {
    createFieldError.password = '密码不能为空'
    valid = false
  } else if (createForm.password.length < 6) {
    createFieldError.password = '密码至少 6 位'
    valid = false
  }

  return valid
}

function openCreate() {
  clearCreateErrors()
  createForm.username = ''
  createForm.password = ''
  createForm.role = 'USER'
  createVisible.value = true
}

async function submitCreate() {
  if (!validateCreateForm()) return

  creating.value = true

  try {
    await createUser({
      username: createForm.username.trim(),
      password: createForm.password,
      role: createForm.role,
    })
    MessagePlugin.success('用户创建成功')
    createVisible.value = false
    await fetchUsers()
  } catch (error) {
    if (error instanceof ApiBusinessError && error.code === 409) {
      createFieldError.username = error.message
    } else {
      const message = error instanceof Error ? error.message : '用户创建失败'
      MessagePlugin.error(message)
    }
  } finally {
    creating.value = false
  }
}

async function handleToggleStatus(user: UserVO, value: unknown) {
  const enabled = Boolean(value)

  if (user.id === currentUserId && !enabled) {
    MessagePlugin.warning('不能禁用当前登录的管理员账号')
    return
  }

  try {
    await updateUserEnabled(user.id, { enabled })
    user.enabled = enabled
    MessagePlugin.success(enabled ? '用户已启用' : '用户已禁用')
  } catch (error) {
    const message = error instanceof Error ? error.message : '状态切换失败'
    MessagePlugin.error(message)
    await fetchUsers({ keepPage: true })
  }
}

async function handleRoleChange(user: UserVO, value: unknown) {
  const newRole = value as UserRole

  if (user.id === currentUserId && newRole === 'USER') {
    MessagePlugin.warning('不能降级当前登录的管理员账号')
    return
  }

  roleUpdating.value[user.id] = true

  try {
    await updateUserRole(user.id, { role: newRole })
    user.role = newRole
    MessagePlugin.success('角色更新成功')
  } catch (error) {
    const message = error instanceof Error ? error.message : '角色更新失败'
    MessagePlugin.error(message)
  } finally {
    roleUpdating.value[user.id] = false
  }
}

function openResetPassword(user: UserVO) {
  passwordUserId.value = user.id
  newPassword.value = ''
  passwordVisible.value = true
}

async function submitResetPassword() {
  if (!passwordUserId.value) return
  if (!newPassword.value || newPassword.value.length < 6) {
    MessagePlugin.warning('密码至少 6 位')
    return
  }

  resetting.value = true

  try {
    await resetPassword(passwordUserId.value, { newPassword: newPassword.value })
    MessagePlugin.success('密码重置成功')
    passwordVisible.value = false
  } catch (error) {
    const message = error instanceof Error ? error.message : '密码重置失败'
    MessagePlugin.error(message)
  } finally {
    resetting.value = false
  }
}

onMounted(() => {
  fetchUsers({ keepPage: true })
})
</script>

<template>
  <section class="admin-page">
    <div class="page-toolbar">
      <div>
        <h1>用户管理</h1>
        <p>管理平台用户账号，支持新增、角色调整、启用/禁用和密码重置。</p>
      </div>

      <div class="toolbar-actions">
        <t-button variant="outline" :loading="loading" @click="fetchUsers({ keepPage: true })">
          <template #icon><RefreshIcon /></template>
          刷新
        </t-button>
        <t-button theme="primary" @click="openCreate">
          <template #icon><AddIcon /></template>
          新增用户
        </t-button>
      </div>
    </div>

    <div class="workspace">
      <form class="filter-bar" @submit.prevent="onSearch">
        <label class="filter-field" for="user-search">
          <span>用户名</span>
          <t-input
            id="user-search"
            v-model="searchUsername"
            clearable
            placeholder="请输入用户名"
            @enter="onSearch"
          >
            <template #prefixIcon><SearchIcon /></template>
          </t-input>
        </label>

        <div class="filter-actions">
          <t-button theme="primary" type="submit" :loading="loading">搜索</t-button>
          <t-button variant="outline" @click="resetSearch">重置</t-button>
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
          <UserIcon class="empty-icon" />
          <strong>用户列表加载失败</strong>
          <p>{{ loadError }}</p>
          <t-button theme="primary" @click="fetchUsers({ keepPage: true })">重新加载</t-button>
        </div>

        <div v-else-if="!userRows.length" class="empty-state">
          <UserIcon class="empty-icon" />
          <strong>暂无用户</strong>
          <p>当前筛选条件下没有用户记录。</p>
          <t-button theme="primary" @click="openCreate">新增用户</t-button>
        </div>

        <template v-else>
          <div class="desktop-table-wrap">
            <table class="data-table">
              <thead>
                <tr>
                  <th>ID</th>
                  <th>用户名</th>
                  <th class="align-center">角色</th>
                  <th class="align-center">状态</th>
                  <th>创建时间</th>
                  <th class="align-right action-head">操作</th>
                </tr>
              </thead>
              <tbody>
                <tr v-for="user in userRows" :key="user.id">
                  <td class="number-text">{{ user.id }}</td>
                  <td class="cell-title">{{ user.username }}</td>
                  <td class="align-center">
                    <t-select
                      :value="user.role"
                      :options="roleOptions"
                      size="small"
                      autowidth
                      :loading="roleUpdating[user.id]"
                      @change="(val: unknown) => handleRoleChange(user, val)"
                    />
                  </td>
                  <td class="align-center">
                    <t-switch
                      :value="user.enabled"
                      size="small"
                      @change="(value: unknown) => handleToggleStatus(user, value)"
                    />
                  </td>
                  <td class="number-text time-cell">{{ formatDateTime(user.createTime) }}</td>
                  <td class="row-actions">
                    <t-button variant="text" size="small" @click="openResetPassword(user)">
                      重置密码
                    </t-button>
                  </td>
                </tr>
              </tbody>
            </table>
          </div>

          <div class="mobile-list">
            <article v-for="user in userRows" :key="user.id" class="mobile-card">
              <div class="mobile-card__head">
                <span class="number-text">#{{ user.id }}</span>
                <strong>{{ user.username }}</strong>
              </div>
              <div class="mobile-card__meta">
                <t-select
                  :value="user.role"
                  :options="roleOptions"
                  size="small"
                  autowidth
                  :loading="roleUpdating[user.id]"
                  @change="(val: unknown) => handleRoleChange(user, val)"
                />
                <t-switch
                  :value="user.enabled"
                  size="small"
                  @change="(value: unknown) => handleToggleStatus(user, value)"
                />
              </div>
              <div class="mobile-card__actions">
                <t-button variant="text" size="small" @click="openResetPassword(user)"
                  >重置密码</t-button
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

    <t-dialog
      v-model:visible="createVisible"
      attach="body"
      header="新增用户"
      width="480px"
      :footer="false"
      destroy-on-close
    >
      <form class="user-form" @submit.prevent="submitCreate">
        <div class="form-field">
          <label class="field-label" for="new-username">用户名</label>
          <t-input
            id="new-username"
            v-model="createForm.username"
            placeholder="请输入用户名"
            :maxlength="50"
          />
          <p v-if="createFieldError.username" class="field-error">
            {{ createFieldError.username }}
          </p>
        </div>

        <div class="form-field">
          <label class="field-label" for="new-password">密码</label>
          <t-input
            id="new-password"
            v-model="createForm.password"
            type="password"
            placeholder="请输入密码（至少 6 位）"
          />
          <p v-if="createFieldError.password" class="field-error">
            {{ createFieldError.password }}
          </p>
        </div>

        <div class="form-field">
          <label class="field-label" for="new-role">角色</label>
          <t-select id="new-role" v-model="createForm.role" :options="roleOptions" />
        </div>

        <div class="dialog-actions">
          <t-button variant="outline" @click="createVisible = false">取消</t-button>
          <t-button theme="primary" type="submit" :loading="creating">创建</t-button>
        </div>
      </form>
    </t-dialog>

    <t-dialog
      v-model:visible="passwordVisible"
      attach="body"
      header="重置密码"
      width="420px"
      :confirm-btn="{ content: '确认重置', theme: 'warning', loading: resetting }"
      cancel-btn="取消"
      @confirm="submitResetPassword"
    >
      <div class="password-dialog-body">
        <t-input v-model="newPassword" type="password" placeholder="请输入新密码（至少 6 位）" />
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
  min-width: 920px;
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
  width: 180px;
}

.data-table th:nth-child(3),
.data-table td:nth-child(3) {
  width: 150px;
}

.data-table th:nth-child(4),
.data-table td:nth-child(4) {
  width: 100px;
}

.data-table th:nth-child(5),
.data-table td:nth-child(5) {
  width: auto;
}

.data-table th:nth-child(6),
.data-table td:nth-child(6) {
  width: 130px;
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

.time-cell {
  font-size: 13px;
}

.row-actions {
  justify-content: flex-end;
  flex-wrap: nowrap;
  min-width: 130px;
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

.user-form {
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

.dialog-actions {
  display: flex;
  justify-content: flex-end;
  gap: 12px;
  padding-top: 6px;
}

.password-dialog-body {
  padding: 8px 0;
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

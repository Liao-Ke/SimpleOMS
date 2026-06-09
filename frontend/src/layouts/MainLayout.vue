<script setup lang="ts">
import type { Component } from 'vue'
import { computed, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { MessagePlugin } from 'tdesign-vue-next'
import {
  AddressBookIcon,
  BillIcon,
  ChevronLeftIcon,
  ChevronRightIcon,
  DataBaseIcon,
  FileIcon,
  LogoutIcon,
  ShopIcon,
  UserIcon,
  ViewListIcon,
} from 'tdesign-icons-vue-next'
import { logoutApi } from '@/api/auth'
import { clearAuth, getUser, isAdmin } from '@/stores/auth'

const route = useRoute()
const router = useRouter()
const user = computed(() => getUser())
const admin = computed(() => isAdmin())
const loggingOut = ref(false)
const menuCollapsed = ref(false)

const pageTitle = computed(() => {
  const routeTitle = route.meta.title as string | undefined
  if (routeTitle) return routeTitle
  if (route.path.startsWith('/admin/')) return '管理后台'
  return '订单调度台'
})

const pageBreadcrumb = computed(() => {
  if (route.path.startsWith('/admin/')) return '管理后台'
  return '订单管理'
})

interface MenuItem {
  to: string
  icon: Component
  label: string
  adminOnly?: boolean
}

const menuItems: MenuItem[] = [
  { to: '/orders', icon: ViewListIcon, label: '订单列表' },
  { to: '/customers', icon: AddressBookIcon, label: '客户管理' },
  { to: '/admin/products', icon: ShopIcon, label: '产品管理', adminOnly: true },
  { to: '/admin/inventory', icon: DataBaseIcon, label: '库存管理', adminOnly: true },
  { to: '/admin/users', icon: UserIcon, label: '用户管理', adminOnly: true },
  { to: '/admin/orders', icon: FileIcon, label: '全站订单', adminOnly: true },
  { to: '/admin/receivables', icon: BillIcon, label: '应收管理', adminOnly: true },
]

const visibleMenuItems = computed(() => menuItems.filter((item) => !item.adminOnly || admin.value))

async function logout() {
  loggingOut.value = true

  try {
    await logoutApi()
    MessagePlugin.success('退出成功')
  } catch (error) {
    const message = error instanceof Error ? error.message : '退出失败，已清空本地登录态'
    MessagePlugin.warning(message)
  } finally {
    clearAuth()
    loggingOut.value = false
    router.replace('/login')
  }
}
</script>

<template>
  <div class="app-shell">
    <aside class="sidebar" :class="{ collapsed: menuCollapsed }" aria-label="主导航">
      <div class="sidebar-brand">
        <span class="brand-mark">S</span>
        <div>
          <strong>SimpleOMS</strong>
          <small>订单工作台</small>
        </div>
      </div>

      <t-menu :value="route.path" :collapsed="menuCollapsed" theme="dark" class="sidebar-menu">
        <t-menu-item v-for="item in visibleMenuItems" :key="item.to" :value="item.to" :to="item.to">
          <template #icon>
            <component :is="item.icon" />
          </template>
          {{ item.label }}
        </t-menu-item>

        <template #operations>
          <t-button
            class="collapse-btn"
            variant="text"
            shape="square"
            @click="menuCollapsed = !menuCollapsed"
          >
            <template #icon>
              <ChevronLeftIcon v-if="!menuCollapsed" />
              <ChevronRightIcon v-else />
            </template>
          </t-button>
        </template>
      </t-menu>
    </aside>

    <div class="main-panel">
      <header class="topbar">
        <div>
          <p class="breadcrumb">{{ pageBreadcrumb }}</p>
          <strong>{{ pageTitle }}</strong>
        </div>

        <div class="topbar-actions">
          <span class="env-badge">DEV</span>
          <span class="user-name">{{ user?.username || '未登录' }}</span>
          <span v-if="admin" class="role-badge role-admin">管理员</span>
          <span v-else class="role-badge role-user">普通用户</span>
          <t-button
            variant="text"
            theme="danger"
            :loading="loggingOut"
            aria-label="退出登录"
            @click="logout"
          >
            <template #icon>
              <LogoutIcon />
            </template>
            退出登录
          </t-button>
        </div>
      </header>

      <main class="content">
        <RouterView />
      </main>
    </div>
  </div>
</template>

<style scoped>
.app-shell {
  display: grid;
  grid-template-columns: 232px minmax(0, 1fr);
  min-height: 100vh;
  background: var(--oms-bg-page);
}

.sidebar {
  position: sticky;
  top: 0;
  height: 100vh;
  display: flex;
  flex-direction: column;
  padding: 20px 0 0;
  color: var(--oms-text-inverse);
  background: #0b3f34;
  transition: width 200ms ease;
  overflow: hidden;
}

.sidebar.collapsed {
  width: 64px;
}

.sidebar-brand {
  display: flex;
  align-items: center;
  gap: 10px;
  min-height: 44px;
  padding: 0 14px 18px;
  margin: 0 8px;
  border-bottom: 1px solid rgba(248, 251, 245, 0.16);
  white-space: nowrap;
}

.collapsed .sidebar-brand {
  justify-content: center;
  padding-left: 0;
  padding-right: 0;
}

.collapsed .sidebar-brand div {
  display: none;
}

.brand-mark {
  display: inline-flex;
  flex-shrink: 0;
  align-items: center;
  justify-content: center;
  width: 34px;
  height: 34px;
  color: #0b3f34;
  font-family: var(--oms-font-number);
  font-weight: 800;
  background: var(--oms-text-inverse);
  border-radius: var(--oms-radius-md);
}

.sidebar-brand strong,
.sidebar-brand small {
  display: block;
}

.sidebar-brand small {
  margin-top: 2px;
  color: rgba(248, 251, 245, 0.72);
  font-size: 12px;
}

.sidebar-menu {
  flex: 1;
  margin-top: 12px;
  overflow-y: auto;
}

.sidebar-menu :deep(.t-menu) {
  background: transparent;
}

.sidebar-menu :deep(.t-menu__item) {
  color: var(--oms-text-inverse);
}

.sidebar-menu :deep(.t-menu__item.t-is-active) {
  background: rgba(248, 251, 245, 0.12);
  color: var(--oms-text-inverse);
}

.sidebar-menu :deep(.t-menu__item:hover:not(.t-is-active)) {
  background: rgba(248, 251, 245, 0.06);
}

.sidebar-menu :deep(.t-menu__operations) {
  border-top: 1px solid rgba(248, 251, 245, 0.12);
  padding: 8px;
}

.collapse-btn {
  color: rgba(248, 251, 245, 0.72) !important;
}

.collapse-btn:hover {
  color: var(--oms-text-inverse) !important;
  background: rgba(248, 251, 245, 0.12) !important;
}

.main-panel {
  display: flex;
  flex-direction: column;
  min-width: 0;
  min-height: 100vh;
}

.topbar {
  position: sticky;
  top: 0;
  z-index: 10;
  display: flex;
  align-items: center;
  justify-content: space-between;
  height: 56px;
  padding: 0 24px;
  background: rgba(255, 255, 255, 0.94);
  border-bottom: 1px solid var(--oms-border-soft);
  backdrop-filter: blur(10px);
}

.topbar strong,
.breadcrumb {
  margin: 0;
}

.breadcrumb {
  margin-bottom: 2px;
  color: var(--oms-text-muted);
  font-size: 12px;
}

.topbar-actions {
  display: flex;
  align-items: center;
  gap: 12px;
}

.env-badge {
  display: inline-flex;
  align-items: center;
  height: 24px;
  padding: 0 8px;
  color: var(--oms-brand);
  font-family: var(--oms-font-number);
  font-size: 12px;
  font-weight: 700;
  background: var(--oms-brand-soft);
  border: 1px solid rgba(15, 91, 73, 0.18);
  border-radius: var(--oms-radius-sm);
}

.user-name {
  max-width: 140px;
  color: var(--oms-text-secondary);
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.role-badge {
  display: inline-flex;
  align-items: center;
  height: 24px;
  padding: 0 8px;
  font-size: 12px;
  font-weight: 600;
  border-radius: var(--oms-radius-sm);
}

.role-admin {
  color: #d54941;
  background: rgba(213, 73, 65, 0.08);
  border: 1px solid rgba(213, 73, 65, 0.2);
}

.role-user {
  color: var(--oms-brand);
  background: var(--oms-brand-soft);
  border: 1px solid rgba(15, 91, 73, 0.18);
}

.content {
  display: flex;
  flex: 1;
  min-height: calc(100vh - 56px);
  padding: 24px;
}

.content :deep(> *) {
  flex: 1;
  min-width: 0;
}

@media (max-width: 960px) {
  .app-shell {
    grid-template-columns: 64px minmax(0, 1fr);
  }

  .sidebar {
    padding: 16px 0 0;
    width: 64px;
  }

  .sidebar.collapsed {
    width: 64px;
  }

  .sidebar-brand {
    justify-content: center;
    padding-bottom: 14px;
  }

  .sidebar-brand div {
    display: none;
  }

  .sidebar-menu :deep(.t-menu__item) {
    justify-content: center;
  }

  .topbar {
    padding: 0 16px;
  }

  .content {
    min-height: calc(100vh - 56px);
    padding: 16px;
  }
}

@media (max-width: 720px) {
  .app-shell {
    display: block;
  }

  .sidebar {
    position: static;
    flex-direction: row;
    align-items: center;
    justify-content: space-between;
    height: auto;
    width: 100%;
    padding: 10px 14px;
  }

  .sidebar.collapsed {
    width: 100%;
  }

  .sidebar-brand {
    padding: 0;
    border: 0;
    margin: 0;
  }

  .sidebar-menu {
    display: none;
  }

  .topbar {
    position: static;
    height: auto;
    min-height: 56px;
    align-items: flex-start;
    gap: 12px;
    padding: 12px 14px;
  }

  .topbar-actions {
    flex-wrap: wrap;
    justify-content: flex-end;
  }

  .content {
    min-height: auto;
  }
}
</style>

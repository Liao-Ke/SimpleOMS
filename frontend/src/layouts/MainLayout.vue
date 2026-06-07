<script setup lang="ts">
import { computed, ref } from 'vue'
import { useRouter } from 'vue-router'
import { MessagePlugin } from 'tdesign-vue-next'
import { LogoutIcon } from 'tdesign-icons-vue-next'
import { logoutApi } from '@/api/auth'
import { clearAuth, getUser } from '@/stores/auth'

const router = useRouter()
const user = computed(() => getUser())
const loggingOut = ref(false)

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
    <aside class="sidebar" aria-label="主导航">
      <div class="sidebar-brand">
        <span class="brand-mark">S</span>
        <div>
          <strong>SimpleOMS</strong>
          <small>订单工作台</small>
        </div>
      </div>

      <nav class="sidebar-nav">
        <RouterLink class="nav-link" to="/orders">
          <span class="nav-indicator"></span>
          <span>订单列表</span>
        </RouterLink>
      </nav>
    </aside>

    <div class="main-panel">
      <header class="topbar">
        <div>
          <p class="breadcrumb">订单管理</p>
          <strong>订单调度台</strong>
        </div>

        <div class="topbar-actions">
          <span class="env-badge">DEV</span>
          <span class="user-name">{{ user?.username || '未登录' }}</span>
          <t-button variant="text" theme="danger" :loading="loggingOut" aria-label="退出登录" @click="logout">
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
  grid-template-columns: 216px minmax(0, 1fr);
  min-height: 100vh;
  background: var(--oms-bg-page);
}

.sidebar {
  position: sticky;
  top: 0;
  height: 100vh;
  padding: 20px 14px;
  color: var(--oms-text-inverse);
  background: #0b3f34;
}

.sidebar-brand {
  display: flex;
  align-items: center;
  gap: 10px;
  min-height: 44px;
  padding: 0 4px 18px;
  border-bottom: 1px solid rgba(248, 251, 245, 0.16);
}

.brand-mark {
  display: inline-flex;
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

.sidebar-nav {
  display: grid;
  gap: 6px;
  margin-top: 18px;
}

.nav-link {
  position: relative;
  display: flex;
  align-items: center;
  gap: 10px;
  height: 40px;
  padding: 0 10px;
  color: var(--oms-text-inverse);
  border: 1px solid rgba(248, 251, 245, 0.14);
  border-radius: var(--oms-radius-md);
  transition: background-color 160ms ease, border-color 160ms ease;
}

.nav-link.router-link-active,
.nav-link:hover {
  background: rgba(248, 251, 245, 0.12);
  border-color: rgba(248, 251, 245, 0.28);
}

.nav-indicator {
  width: 3px;
  height: 20px;
  background: #c6a26d;
  border-radius: 2px;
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
    grid-template-columns: 72px minmax(0, 1fr);
  }

  .sidebar {
    padding: 16px 10px;
  }

  .sidebar-brand {
    justify-content: center;
    padding-bottom: 14px;
  }

  .sidebar-brand div,
  .nav-link span:last-child {
    display: none;
  }

  .nav-link {
    justify-content: center;
    padding: 0;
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
    display: flex;
    align-items: center;
    justify-content: space-between;
    height: auto;
    padding: 10px 14px;
  }

  .sidebar-brand {
    padding: 0;
    border: 0;
  }

  .sidebar-nav {
    margin: 0;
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

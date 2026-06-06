<script setup lang="ts">
import { computed } from 'vue'
import { useRouter } from 'vue-router'
import { isLoggedIn } from '@/stores/auth'

const router = useRouter()
const targetPath = computed(() => (isLoggedIn() ? '/orders' : '/login'))

function goBack() {
  router.replace(targetPath.value)
}
</script>

<template>
  <main class="not-found-page">
    <section class="not-found-panel">
      <p class="error-code number-text">404</p>
      <h1>页面不存在</h1>
      <p>当前地址没有对应页面。</p>
      <t-button theme="primary" @click="goBack">返回订单列表</t-button>
    </section>
  </main>
</template>

<style scoped>
.not-found-page {
  display: grid;
  place-items: center;
  min-height: 100vh;
  padding: 24px;
  background: var(--oms-bg-page);
}

.not-found-panel {
  width: min(100%, 420px);
  padding: 24px;
  text-align: center;
  background: var(--oms-bg-surface);
  border: 1px solid var(--oms-border-soft);
  border-left: 3px solid var(--oms-brand);
  border-radius: var(--oms-radius-md);
}

.error-code {
  margin: 0;
  color: var(--oms-brand);
  font-size: 40px;
  font-weight: 800;
}

.not-found-panel h1 {
  margin: 8px 0 6px;
  font-size: 22px;
}

.not-found-panel p:not(.error-code) {
  margin: 0 0 18px;
  color: var(--oms-text-secondary);
}
</style>

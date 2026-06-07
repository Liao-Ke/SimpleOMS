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
  <main class="forbidden-page">
    <section class="forbidden-panel">
      <p class="error-code number-text">403</p>
      <h1>无权限访问</h1>
      <p>您没有访问此页面的权限，请联系管理员。</p>
      <t-button theme="primary" @click="goBack">返回订单列表</t-button>
    </section>
  </main>
</template>

<style scoped>
.forbidden-page {
  display: grid;
  place-items: center;
  min-height: 100vh;
  padding: 24px;
  background: var(--oms-bg-page);
}

.forbidden-panel {
  width: min(100%, 420px);
  padding: 24px;
  text-align: center;
  background: var(--oms-bg-surface);
  border: 1px solid var(--oms-border-soft);
  border-left: 3px solid #d54941;
  border-radius: var(--oms-radius-md);
}

.error-code {
  margin: 0;
  color: #d54941;
  font-size: 40px;
  font-weight: 800;
}

.forbidden-panel h1 {
  margin: 8px 0 6px;
  font-size: 22px;
}

.forbidden-panel p:not(.error-code) {
  margin: 0 0 18px;
  color: var(--oms-text-secondary);
}
</style>

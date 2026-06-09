<script setup lang="ts">
import { onMounted, reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { MessagePlugin } from 'tdesign-vue-next'
import { LockOnIcon, UserIcon } from 'tdesign-icons-vue-next'
import { loginApi } from '@/api/auth'
import { setAuth } from '@/stores/auth'

const router = useRouter()
const loading = ref(false)
const errorMessage = ref('')
const form = reactive({
  username: '',
  password: '',
})

function validate() {
  if (!form.username.trim()) {
    errorMessage.value = '请输入用户名'
    return false
  }

  if (!form.password) {
    errorMessage.value = '请输入密码'
    return false
  }

  return true
}

async function submitLogin() {
  errorMessage.value = ''

  if (!validate()) {
    return
  }

  loading.value = true

  try {
    const data = await loginApi({
      username: form.username.trim(),
      password: form.password,
    })

    setAuth(data)
    MessagePlugin.success('登录成功')
    router.replace('/orders')
  } catch (error) {
    errorMessage.value = error instanceof Error ? error.message : '登录失败'
  } finally {
    loading.value = false
  }
}

onMounted(() => {
  if (sessionStorage.getItem('simpleoms_auth_expired')) {
    sessionStorage.removeItem('simpleoms_auth_expired')
    MessagePlugin.warning('登录已过期，请重新登录')
  }
})
</script>

<template>
  <main class="login-page">
    <section class="login-brand" aria-label="系统信息">
      <span class="brand-kicker">SimpleOMS</span>
      <h1>轻量订单管理工作台</h1>
      <p>专注订单录入、筛选、审核与状态流转，让小型商贸团队的日常处理更清楚。</p>
      <div class="account-hints">
        <span>测试账号：admin / 123456</span>
        <span>测试账号：user1 / 123456</span>
      </div>
    </section>

    <section class="login-panel" aria-label="登录系统">
      <div class="panel-heading">
        <span class="panel-mark">S</span>
        <div>
          <h2>登录系统</h2>
          <p>进入订单调度台</p>
        </div>
      </div>

      <form class="login-form" @submit.prevent="submitLogin">
        <div v-if="errorMessage" class="login-error" role="alert">{{ errorMessage }}</div>

        <label class="login-field" for="username">
          <span>用户名</span>
          <t-input
            id="username"
            v-model="form.username"
            clearable
            autocomplete="username"
            placeholder="请输入用户名"
            @enter="submitLogin"
          >
            <template #prefixIcon>
              <UserIcon />
            </template>
          </t-input>
        </label>

        <label class="login-field" for="password">
          <span>密码</span>
          <t-input
            id="password"
            v-model="form.password"
            type="password"
            autocomplete="current-password"
            placeholder="请输入密码"
            @enter="submitLogin"
          >
            <template #prefixIcon>
              <LockOnIcon />
            </template>
          </t-input>
        </label>

        <t-button block theme="primary" type="submit" size="large" :loading="loading"
          >登录</t-button
        >
      </form>
    </section>
  </main>
</template>

<style scoped>
.login-page {
  display: grid;
  grid-template-columns: minmax(320px, 520px) minmax(360px, 400px);
  align-items: center;
  justify-content: center;
  gap: 72px;
  min-height: 100vh;
  padding: 48px 32px;
  background-color: var(--oms-bg-page);
  background-image:
    linear-gradient(rgba(15, 91, 73, 0.06) 1px, transparent 1px),
    linear-gradient(90deg, rgba(15, 91, 73, 0.06) 1px, transparent 1px);
  background-size: 28px 28px;
}

.login-brand {
  display: grid;
  gap: 18px;
}

.brand-kicker {
  color: var(--oms-brand);
  font-family: var(--oms-font-number);
  font-size: 14px;
  font-weight: 800;
}

.login-brand h1 {
  margin: 0;
  color: var(--oms-text-primary);
  font-size: 40px;
  line-height: 1.16;
  letter-spacing: 0;
}

.login-brand p {
  max-width: 440px;
  margin: 0;
  color: var(--oms-text-secondary);
  font-size: 16px;
  line-height: 1.8;
}

.account-hints {
  display: grid;
  gap: 8px;
  color: var(--oms-text-secondary);
  font-family: var(--oms-font-number);
  font-size: 14px;
}

.login-panel {
  width: 100%;
  padding: 24px;
  background: var(--oms-bg-surface);
  border: 1px solid var(--oms-border-soft);
  border-radius: var(--oms-radius-md);
  box-shadow: var(--oms-shadow-surface);
}

.panel-heading {
  display: flex;
  align-items: center;
  gap: 12px;
  margin-bottom: 24px;
}

.panel-mark {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  width: 40px;
  height: 40px;
  color: var(--oms-text-inverse);
  font-family: var(--oms-font-number);
  font-weight: 800;
  background: var(--oms-brand);
  border-radius: var(--oms-radius-md);
}

.panel-heading h2,
.panel-heading p {
  margin: 0;
}

.panel-heading h2 {
  font-size: 20px;
}

.panel-heading p {
  margin-top: 3px;
  color: var(--oms-text-muted);
  font-size: 13px;
}

.login-form {
  display: grid;
  gap: 16px;
}

.login-field {
  display: grid;
  gap: 8px;
  color: var(--oms-text-secondary);
  font-weight: 600;
}

.login-error {
  padding: 10px 12px;
  color: var(--oms-danger);
  background: var(--oms-danger-bg);
  border: 1px solid rgba(180, 35, 24, 0.18);
  border-left: 3px solid var(--oms-danger);
  border-radius: var(--oms-radius-sm);
}

@media (max-width: 840px) {
  .login-page {
    grid-template-columns: minmax(0, 400px);
    gap: 24px;
    padding: 28px 16px;
  }

  .login-brand {
    display: none;
  }
}
</style>

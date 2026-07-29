<script setup lang="ts">
import { reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { authApi } from '../api/services'
import { ApiError } from '../api/http'
import { useSession } from '../state/session'
import UiIcon from '../components/UiIcon.vue'

const router = useRouter()
const { applyTokens, loadUser } = useSession()
const form = reactive({ username: '', password: '' })
const loading = ref(false)
const errorText = ref('')

const submit = async () => {
  loading.value = true
  errorText.value = ''
  try {
    const result = await authApi.login(form.username, form.password)
    applyTokens(result.accessToken, result.refreshToken)
    await loadUser()
    await router.push('/')
  } catch (cause) {
    errorText.value = cause instanceof ApiError && cause.code === 'FEATURE_NOT_IMPLEMENTED'
      ? '登录接口已完成对接，后端认证能力尚待实现。'
      : cause instanceof Error ? cause.message : '登录失败，请稍后重试。'
  } finally {
    loading.value = false
  }
}
</script>

<template>
  <main class="login-page">
    <section class="login-story">
      <RouterLink to="/" class="login-brand"><span class="brand-mark"><UiIcon name="shield" :size="23" /></span>ShopPilot</RouterLink>
      <div><h1>让每一次售后操作，都清晰、可控、可追踪。</h1><p>订单、物流、政策与智能助手集中在一个安全工作台。</p></div>
      <ul><li><UiIcon name="shield" />身份与资源归属双重校验</li><li><UiIcon name="return" />退款前展示金额与操作预览</li><li><UiIcon name="spark" />智能助手只通过受控业务工具执行</li></ul>
    </section>
    <section class="login-panel">
      <div class="login-card">
        <div><h2>欢迎回来</h2><p>登录后查看你的订单和服务进度。</p></div>
        <el-alert v-if="errorText" :title="errorText" type="warning" :closable="false" show-icon />
        <el-form label-position="top" @submit.prevent="submit">
          <el-form-item label="用户名"><el-input v-model="form.username" size="large" autocomplete="username" placeholder="请输入用户名" /></el-form-item>
          <el-form-item label="密码"><el-input v-model="form.password" size="large" type="password" show-password autocomplete="current-password" placeholder="请输入密码" @keyup.enter="submit" /></el-form-item>
          <el-button type="primary" size="large" :loading="loading" :disabled="!form.username || !form.password" native-type="submit">登录</el-button>
        </el-form>
        <p class="login-foot">当前认证 Controller 已接入；业务未实现时会明确返回 501，不会使用模拟令牌。</p>
      </div>
    </section>
  </main>
</template>

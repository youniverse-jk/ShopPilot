<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { http, REFRESH_TOKEN_KEY } from '../api/http'
import { authApi } from '../api/services'
import { useSession } from '../state/session'
import UiIcon from './UiIcon.vue'

defineProps<{ title: string; description?: string }>()

const route = useRoute()
const router = useRouter()
const drawerOpen = ref(false)
const backendHealthy = ref<boolean | null>(null)
const { state, authenticated, clear, loadUser } = useSession()

const navItems = [
  { path: '/', label: '工作台', icon: 'home' },
  { path: '/orders', label: '我的订单', icon: 'order' },
  { path: '/after-sales', label: '售后服务', icon: 'return' },
  { path: '/tickets', label: '客服工单', icon: 'ticket' },
  { path: '/policies', label: '政策查询', icon: 'book' },
  { path: '/agent', label: '智能助手', icon: 'spark' },
]

const currentPath = computed(() => route.path)

const signOut = async () => {
  const refreshToken = localStorage.getItem(REFRESH_TOKEN_KEY)
  try {
    if (refreshToken) await authApi.logout(refreshToken)
  } finally {
    clear()
    await router.push('/login')
  }
}

onMounted(async () => {
  void loadUser().catch(() => undefined)
  try {
    const response = await http.get<{ status: string }>('/actuator/health')
    backendHealthy.value = response.data.status === 'UP'
  } catch {
    backendHealthy.value = false
  }
})
</script>

<template>
  <div class="app-shell" :class="{ 'nav-open': drawerOpen }">
    <button class="nav-scrim" aria-label="关闭导航" @click="drawerOpen = false" />
    <aside class="app-nav">
      <div class="brand-row">
        <span class="brand-mark"><UiIcon name="shield" :size="21" /></span>
        <span class="brand-copy"><span class="brand-name">ShopPilot</span><small>受控业务工作台</small></span>
        <button class="icon-button nav-close" aria-label="关闭导航" @click="drawerOpen = false"><UiIcon name="close" /></button>
      </div>
      <span class="nav-kicker">业务导航</span>
      <nav class="nav-list" aria-label="主要导航">
        <RouterLink
          v-for="item in navItems"
          :key="item.path"
          :to="item.path"
          class="nav-item"
          :class="{ active: currentPath === item.path }"
          @click="drawerOpen = false"
        >
          <UiIcon :name="item.icon" />
          <span>{{ item.label }}</span>
        </RouterLink>
      </nav>
      <div class="nav-foot">
        <div class="trust-note"><UiIcon name="shield" :size="17" /><span>受控执行 · 全程留痕</span></div>
        <button v-if="authenticated" class="nav-action" @click="signOut"><UiIcon name="logout" :size="18" />退出登录</button>
        <RouterLink v-else class="nav-action" to="/login"><UiIcon name="arrow" :size="18" />前往登录</RouterLink>
      </div>
    </aside>

    <section class="app-main">
      <header class="topbar">
        <button class="icon-button menu-button" aria-label="打开导航" @click="drawerOpen = true"><UiIcon name="menu" /></button>
        <div class="page-heading">
          <h1>{{ title }}</h1>
          <p v-if="description">{{ description }}</p>
        </div>
        <div class="topbar-actions">
          <span class="health-state" :class="{ online: backendHealthy }">
            <i />{{ backendHealthy === null ? '连接检测中' : backendHealthy ? '服务已连接' : '服务未连接' }}
          </span>
          <div class="user-chip">
            <span class="avatar">{{ state.user?.displayName?.slice(0, 1) || '访' }}</span>
            <span class="user-copy"><strong>{{ state.user?.displayName || '访客模式' }}</strong><small>{{ state.user?.username || '请先登录' }}</small></span>
          </div>
        </div>
      </header>
      <main class="page-content"><slot /></main>
    </section>
  </div>
</template>

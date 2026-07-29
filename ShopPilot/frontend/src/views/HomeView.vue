<script setup lang="ts">
import { onMounted, ref } from 'vue'
import AppShell from '../components/AppShell.vue'
import ApiFeedback from '../components/ApiFeedback.vue'
import UiIcon from '../components/UiIcon.vue'
import { orderApi } from '../api/services'
import type { OrderSummary } from '../api/types'
import { useSession } from '../state/session'

const orders = ref<OrderSummary[]>([])
const loading = ref(true)
const error = ref<unknown>(null)
const { authenticated } = useSession()

const load = async () => {
  loading.value = true
  error.value = null
  try {
    orders.value = (await orderApi.list({ pageSize: 5 })).items
  } catch (cause) {
    error.value = cause
  } finally {
    loading.value = false
  }
}

onMounted(() => {
  if (authenticated.value) void load()
  else loading.value = false
})
</script>

<template>
  <AppShell title="工作台" description="从订单查询到售后执行，每一步都经过明确确认。">
    <section class="welcome-strip">
      <div class="welcome-copy"><span class="section-kicker">受控业务协作</span><h2>今天需要处理什么？</h2><p>查询订单、追踪物流，或让智能助手帮你梳理售后方案。</p></div>
      <div class="welcome-flow" aria-label="业务执行流程">
        <div><span><UiIcon name="order" :size="18" /></span><strong>查询订单</strong><small>读取真实状态</small></div>
        <i />
        <div><span><UiIcon name="shield" :size="18" /></span><strong>处理售后</strong><small>生成操作预览</small></div>
        <i />
        <div><span><UiIcon name="arrow" :size="18" /></span><strong>确认执行</strong><small>验证并留痕</small></div>
      </div>
      <RouterLink class="primary-link" to="/agent"><UiIcon name="spark" :size="18" />开始咨询<UiIcon name="arrow" :size="17" /></RouterLink>
    </section>

    <div class="dashboard-grid">
      <section class="content-panel orders-panel">
        <div class="panel-head"><div><h2>最近订单</h2><p>只显示当前账号下的订单</p></div><RouterLink to="/orders">查看全部</RouterLink></div>
        <el-skeleton v-if="loading" :rows="4" animated />
        <ApiFeedback v-else-if="error" :error="error" />
        <div v-else-if="orders.length === 0" class="empty-block dashboard-empty">
          <span class="empty-visual"><UiIcon :name="authenticated ? 'order' : 'shield'" :size="30" /></span>
          <strong>{{ authenticated ? '暂无订单' : '请先登录以查看订单' }}</strong>
          <span>{{ authenticated ? '订单创建后会显示在这里。' : '为保障数据安全，完成身份验证后才会访问订单信息。' }}</span>
          <RouterLink v-if="!authenticated" class="secondary-link" to="/login"><UiIcon name="logout" :size="17" />前往登录</RouterLink>
        </div>
        <div v-else class="order-rows">
          <RouterLink v-for="order in orders" :key="order.orderNo" :to="`/orders?orderNo=${order.orderNo}`" class="order-row">
            <div><strong>{{ order.orderNo }}</strong><span>{{ new Date(order.createdAt).toLocaleString('zh-CN') }}</span></div>
            <div><strong>¥{{ order.paidAmount }}</strong><span>{{ order.itemCount }} 件商品</span></div>
            <el-tag effect="plain" size="small">{{ order.status }}</el-tag>
            <UiIcon name="arrow" :size="17" />
          </RouterLink>
        </div>
      </section>

      <aside class="content-panel guide-panel">
        <div class="panel-head"><div><h2>安全操作流程</h2><p>写操作不会被一句话直接触发</p></div></div>
        <ol class="safety-steps">
          <li><span>1</span><div><strong>查询真实状态</strong><p>先读取订单、物流和政策信息。</p></div></li>
          <li><span>2</span><div><strong>生成操作预览</strong><p>金额、数量和政策版本清晰可见。</p></div></li>
          <li><span>3</span><div><strong>由你明确确认</strong><p>高风险操作还会进入人工审批。</p></div></li>
        </ol>
        <RouterLink class="secondary-link" to="/policies"><UiIcon name="book" :size="18" />查询当前售后政策</RouterLink>
      </aside>
    </div>
  </AppShell>
</template>

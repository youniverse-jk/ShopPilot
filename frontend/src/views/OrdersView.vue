<script setup lang="ts">
import { onMounted, reactive, ref } from 'vue'
import { useRoute } from 'vue-router'
import AppShell from '../components/AppShell.vue'
import ApiFeedback from '../components/ApiFeedback.vue'
import UiIcon from '../components/UiIcon.vue'
import { orderApi } from '../api/services'
import type { LogisticsResult, OrderDetail, OrderSummary } from '../api/types'

const route = useRoute()
const filters = reactive({ status: '' })
const orders = ref<OrderSummary[]>([])
const selected = ref<OrderDetail | null>(null)
const logistics = ref<LogisticsResult | null>(null)
const loading = ref(false)
const detailLoading = ref(false)
const error = ref<unknown>(null)

const loadOrders = async () => {
  loading.value = true; error.value = null
  try {
    orders.value = (await orderApi.list({ status: filters.status || undefined, pageSize: 20 })).items
    const requested = typeof route.query.orderNo === 'string' ? route.query.orderNo : undefined
    if (requested) await selectOrder(requested)
  } catch (cause) { error.value = cause } finally { loading.value = false }
}

const selectOrder = async (orderNo: string) => {
  detailLoading.value = true; error.value = null
  try {
    const [detail, shipping] = await Promise.all([orderApi.detail(orderNo), orderApi.logistics(orderNo)])
    selected.value = detail; logistics.value = shipping
  } catch (cause) { error.value = cause } finally { detailLoading.value = false }
}

onMounted(loadOrders)
</script>

<template>
  <AppShell title="我的订单" description="订单归属由服务端认证上下文判断，不从页面传递用户编号。">
    <div class="split-workspace">
      <section class="content-panel list-pane">
        <div class="panel-head"><div><h2>订单列表</h2><p>按创建时间倒序</p></div></div>
        <div class="filter-bar">
          <el-select v-model="filters.status" clearable placeholder="全部状态" @change="loadOrders">
            <el-option v-for="status in ['PAID','WAITING_SHIPMENT','SHIPPED','DELIVERED','CANCELLED']" :key="status" :label="status" :value="status" />
          </el-select>
          <el-button @click="loadOrders"><UiIcon name="search" :size="16" />刷新</el-button>
        </div>
        <el-skeleton v-if="loading" :rows="6" animated />
        <ApiFeedback v-else-if="error && !selected" :error="error" />
        <div v-else-if="!orders.length" class="empty-block"><UiIcon name="order" :size="28" /><strong>暂无匹配订单</strong><span>调整筛选条件后重试。</span></div>
        <button v-for="order in orders" :key="order.orderNo" class="select-row" :class="{ selected: selected?.orderNo === order.orderNo }" @click="selectOrder(order.orderNo)">
          <div><strong>{{ order.orderNo }}</strong><span>{{ order.itemCount }} 件 · {{ order.fulfillmentStatus }}</span></div>
          <div><strong>¥{{ order.paidAmount }}</strong><span>{{ new Date(order.createdAt).toLocaleDateString('zh-CN') }}</span></div>
        </button>
      </section>

      <section class="content-panel detail-pane">
        <el-skeleton v-if="detailLoading" :rows="9" animated />
        <ApiFeedback v-else-if="error" :error="error" />
        <div v-else-if="!selected" class="empty-block large"><UiIcon name="arrow" :size="30" /><strong>选择一个订单</strong><span>这里会显示商品、金额和物流轨迹。</span></div>
        <template v-else>
          <div class="detail-title"><div><span>订单详情</span><h2>{{ selected.orderNo }}</h2></div><el-tag effect="plain">{{ selected.status }}</el-tag></div>
          <dl class="amount-grid"><div><dt>商品金额</dt><dd>¥{{ selected.goodsAmount }}</dd></div><div><dt>优惠</dt><dd>- ¥{{ selected.discountAmount }}</dd></div><div><dt>实付金额</dt><dd class="accent">¥{{ selected.paidAmount }}</dd></div></dl>
          <h3 class="section-title">商品</h3>
          <div v-for="item in selected.items" :key="item.orderItemNo" class="item-row"><div class="product-placeholder"><UiIcon name="order" /></div><div><strong>{{ item.productName }}</strong><span>{{ item.orderItemNo }} · 数量 {{ item.quantity }}</span></div><strong>¥{{ item.paidAmount }}</strong></div>
          <div class="section-title row-between"><h3>物流进度</h3><span v-if="logistics?.shipments[0]">{{ logistics.shipments[0].trackingNoMasked }}</span></div>
          <el-timeline v-if="logistics?.shipments[0]?.events.length">
            <el-timeline-item v-for="event in logistics.shipments[0].events" :key="event.occurredAt" :timestamp="new Date(event.occurredAt).toLocaleString('zh-CN')"><strong>{{ event.description }}</strong><p>{{ event.location }}</p></el-timeline-item>
          </el-timeline>
          <div v-else class="inline-empty">暂无物流轨迹</div>
          <div class="detail-actions"><RouterLink :to="`/after-sales?orderNo=${selected.orderNo}`" class="primary-link"><UiIcon name="return" :size="18" />申请售后</RouterLink></div>
        </template>
      </section>
    </div>
  </AppShell>
</template>

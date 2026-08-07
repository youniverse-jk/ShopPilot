<script setup lang="ts">
import { onMounted, reactive, ref } from 'vue'
import AppShell from '../components/AppShell.vue'
import ApiFeedback from '../components/ApiFeedback.vue'
import UiIcon from '../components/UiIcon.vue'
import { ticketApi } from '../api/services'
import type { OperationResult, UnknownRecord } from '../api/types'

const tickets = ref<UnknownRecord[]>([])
const form = reactive({ type: 'LOGISTICS_EXCEPTION', orderNo: '', subject: '', description: '' })
const preview = ref<OperationResult | null>(null)
const error = ref<unknown>(null)
const loading = ref(false)

const load = async () => {
  loading.value = true; error.value = null
  try { tickets.value = (await ticketApi.list({ pageSize: 20 })).items } catch (cause) { error.value = cause } finally { loading.value = false }
}
const createPreview = async () => {
  loading.value = true; error.value = null
  try { preview.value = await ticketApi.preview({ ...form }) } catch (cause) { error.value = cause } finally { loading.value = false }
}
onMounted(load)
</script>

<template>
  <AppShell title="客服工单" description="工单创建同样先生成预览，避免重复提交和误操作。">
    <div class="form-workspace tickets-layout">
      <section class="content-panel form-pane">
        <div class="panel-head"><div><h2>新建工单预览</h2><p>确认前不会创建真实工单。</p></div></div>
        <el-form label-position="top" class="business-form">
          <div class="form-grid">
            <el-form-item label="问题类型"><el-select v-model="form.type"><el-option label="物流异常" value="LOGISTICS_EXCEPTION" /><el-option label="订单问题" value="ORDER_ISSUE" /></el-select></el-form-item>
            <el-form-item label="关联订单"><el-input v-model="form.orderNo" placeholder="订单号" /></el-form-item>
            <el-form-item label="主题" class="span-two"><el-input v-model="form.subject" maxlength="120" show-word-limit /></el-form-item>
            <el-form-item label="问题描述" class="span-two"><el-input v-model="form.description" type="textarea" :rows="5" maxlength="2000" show-word-limit /></el-form-item>
          </div>
          <div class="form-actions"><el-button type="primary" :loading="loading" :disabled="!form.orderNo || !form.subject || !form.description" @click="createPreview">生成工单预览</el-button></div>
        </el-form>
        <ApiFeedback v-if="error" :error="error" />
        <div v-if="preview" class="success-strip"><UiIcon name="shield" /><div><strong>预览已创建</strong><span>{{ preview.operationId }} · {{ preview.status }}</span></div><RouterLink :to="`/after-sales?operationId=${preview.operationId}`">前往确认</RouterLink></div>
      </section>
      <aside class="content-panel list-pane compact-list">
        <div class="panel-head"><div><h2>我的工单</h2><p>仅展示用户可见事件</p></div><button class="text-button" @click="load">刷新</button></div>
        <el-skeleton v-if="loading" :rows="5" animated />
        <div v-else-if="!tickets.length" class="empty-block large"><UiIcon name="ticket" :size="30" /><strong>暂无工单</strong><span>需要人工协助时，可以先创建工单预览。</span></div>
        <div v-else v-for="ticket in tickets" :key="String(ticket.ticketNo)" class="generic-row"><div><strong>{{ ticket.subject }}</strong><span>{{ ticket.ticketNo }}</span></div><el-tag effect="plain">{{ ticket.status }}</el-tag></div>
      </aside>
    </div>
  </AppShell>
</template>

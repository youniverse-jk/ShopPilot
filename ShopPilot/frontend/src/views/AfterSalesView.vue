<script setup lang="ts">
import { onMounted, reactive, ref } from 'vue'
import { useRoute } from 'vue-router'
import AppShell from '../components/AppShell.vue'
import ApiFeedback from '../components/ApiFeedback.vue'
import UiIcon from '../components/UiIcon.vue'
import { afterSalesApi, catalogApi, operationApi } from '../api/services'
import type { AfterSalesMetadata, EligibilityResult, OperationResult } from '../api/types'

const route = useRoute()
const form = reactive({
  orderNo: typeof route.query.orderNo === 'string' ? route.query.orderNo : '',
  orderItemNo: '', type: '', quantity: 1, reasonCode: '',
})
const metadata = ref<AfterSalesMetadata | null>(null)
const eligibility = ref<EligibilityResult | null>(null)
const operation = ref<OperationResult | null>(null)
const token = ref('')
const loading = ref(false)
const error = ref<unknown>(null)

const reasons = () => metadata.value?.reasonCodes.filter((reason) => !form.type || reason.applicableTypes.includes(form.type)) ?? []

const check = async () => {
  loading.value = true; error.value = null; eligibility.value = null; operation.value = null
  try { eligibility.value = await afterSalesApi.eligibility({ ...form }) } catch (cause) { error.value = cause } finally { loading.value = false }
}

const preview = async () => {
  loading.value = true; error.value = null
  try {
    operation.value = await afterSalesApi.preview({ ...form, calculationRef: eligibility.value?.calculationRef })
    token.value = operation.value.confirmationToken ?? ''
  } catch (cause) { error.value = cause } finally { loading.value = false }
}

const confirm = async () => {
  if (!operation.value || !token.value) return
  loading.value = true; error.value = null
  try { operation.value = await operationApi.confirm(operation.value, token.value) } catch (cause) { error.value = cause } finally { loading.value = false }
}

onMounted(async () => {
  try { metadata.value = await catalogApi.afterSalesMetadata() } catch { /* 表单仍可手动输入稳定代码 */ }
})
</script>

<template>
  <AppShell title="售后服务" description="先检查资格并生成预览，确认后才会提交真实业务操作。">
    <ol class="workflow-ribbon" aria-label="售后申请步骤">
      <li class="active"><span>01</span><div><strong>填写申请</strong><small>提供订单项与原因</small></div></li>
      <li><span>02</span><div><strong>资格校验</strong><small>读取最新业务状态</small></div></li>
      <li><span>03</span><div><strong>操作预览</strong><small>核对金额与版本</small></div></li>
      <li><span>04</span><div><strong>确认执行</strong><small>复核、审批并留痕</small></div></li>
    </ol>
    <div class="form-workspace">
      <section class="content-panel form-pane">
        <div class="panel-head"><div><h2>创建售后预览</h2><p>页面输入不是资格证明，服务端会重新读取订单状态。</p></div></div>
        <el-form label-position="top" class="business-form" @submit.prevent="check">
          <div class="form-grid">
            <el-form-item label="订单号"><el-input v-model="form.orderNo" placeholder="例如 ORD202607180001" /></el-form-item>
            <el-form-item label="订单项号"><el-input v-model="form.orderItemNo" placeholder="例如 OI202607180001" /></el-form-item>
            <el-form-item label="售后类型">
              <el-select v-model="form.type" filterable allow-create placeholder="选择或输入类型">
                <el-option v-for="item in metadata?.afterSalesTypes ?? []" :key="item.code" :label="item.label" :value="item.code" />
              </el-select>
            </el-form-item>
            <el-form-item label="申请数量"><el-input-number v-model="form.quantity" :min="1" :max="999" /></el-form-item>
            <el-form-item label="申请原因" class="span-two">
              <el-select v-model="form.reasonCode" filterable allow-create placeholder="选择或输入原因代码">
                <el-option v-for="item in reasons()" :key="item.code" :label="item.label" :value="item.code" />
              </el-select>
            </el-form-item>
          </div>
          <div class="form-actions"><el-button :loading="loading" :disabled="!form.orderNo || !form.orderItemNo || !form.type || !form.reasonCode" @click="check">检查资格</el-button><el-button type="primary" :loading="loading" :disabled="!eligibility?.eligible" @click="preview">生成操作预览</el-button></div>
        </el-form>
        <ApiFeedback v-if="error" :error="error" />
      </section>

      <aside class="content-panel preview-pane">
        <div class="panel-head"><div><h2>{{ operation ? '需要确认' : '操作预览' }}</h2><p>金额、版本和政策变化时，原确认会失效。</p></div></div>
        <div v-if="!eligibility && !operation" class="empty-block large"><UiIcon name="shield" :size="30" /><strong>尚未生成预览</strong><span>请先填写订单项并检查售后资格。</span></div>
        <template v-else-if="operation">
          <div class="operation-state"><span class="state-dot" /><div><strong>{{ operation.status }}</strong><span>{{ operation.operationId }}</span></div></div>
          <dl class="preview-list"><div v-for="(value, key) in operation.summary" :key="key"><dt>{{ key }}</dt><dd>{{ value }}</dd></div><div><dt>预览版本</dt><dd>v{{ operation.previewVersion }}</dd></div><div><dt>资源版本</dt><dd>{{ operation.resourceVersion }}</dd></div></dl>
          <el-form-item label="一次性确认令牌"><el-input v-model="token" type="password" show-password placeholder="令牌仅在签发时返回一次" /></el-form-item>
          <div class="confirmation-note"><UiIcon name="shield" :size="18" /><span>确认后仍会进行归属、最新状态、金额、风险和审批检查。</span></div>
          <el-button type="primary" size="large" class="full-button" :loading="loading" :disabled="!token" @click="confirm">确认操作</el-button>
        </template>
        <template v-else-if="eligibility">
          <div class="eligibility-result"><span class="result-mark"><UiIcon name="shield" :size="24" /></span><div><strong>{{ eligibility.eligible ? '当前满足申请条件' : '当前不满足申请条件' }}</strong><p v-if="eligibility.policy">依据《{{ eligibility.policy.title }}》{{ eligibility.policy.version }}</p></div></div>
          <ul class="constraint-list"><li v-for="item in eligibility.constraints" :key="item">{{ item }}</li></ul>
        </template>
      </aside>
    </div>
  </AppShell>
</template>

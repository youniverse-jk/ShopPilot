<script setup lang="ts">
import { ref } from 'vue'
import AppShell from '../components/AppShell.vue'
import ApiFeedback from '../components/ApiFeedback.vue'
import UiIcon from '../components/UiIcon.vue'
import { knowledgeApi } from '../api/services'
import type { PolicySearchResult } from '../api/types'

const query = ref('')
const categoryCode = ref('')
const result = ref<PolicySearchResult | null>(null)
const loading = ref(false)
const error = ref<unknown>(null)

const search = async () => {
  loading.value = true; error.value = null; result.value = null
  try { result.value = await knowledgeApi.search({ query: query.value, categoryCode: categoryCode.value || undefined, maxCitations: 5 }) } catch (cause) { error.value = cause } finally { loading.value = false }
}
</script>

<template>
  <AppShell title="政策查询" description="回答附带当前有效政策引用，无法确认时不会编造结论。">
    <section class="policy-search">
      <div class="search-intro"><h2>你想了解什么售后政策？</h2><p>例如“耳机质量问题可以退货吗？”最终资格仍以具体订单检查为准。</p></div>
      <div class="search-box"><UiIcon name="search" :size="21" /><el-input v-model="query" placeholder="输入商品或售后问题" size="large" @keyup.enter="search" /><el-select v-model="categoryCode" clearable placeholder="全部类目"><el-option label="数码" value="DIGITAL" /><el-option label="服装" value="APPAREL" /></el-select><el-button type="primary" size="large" :loading="loading" :disabled="!query.trim()" @click="search">查询政策</el-button></div>
    </section>
    <ApiFeedback v-if="error" :error="error" />
    <section v-if="result" class="policy-result">
      <div class="answer-panel"><span class="answer-icon"><UiIcon name="book" :size="23" /></span><div><h2>{{ result.answerable ? '政策回答' : '暂时无法可靠回答' }}</h2><p>{{ result.answer || '当前知识库没有足够可靠的政策依据，请联系人工客服。' }}</p><small>政策检索结果不代表售后资格或执行授权。</small></div></div>
      <div class="citation-list"><h3>引用依据</h3><article v-for="citation in result.citations" :key="`${citation.documentTitle}-${citation.section}`"><div><strong>{{ citation.documentTitle }}</strong><span>{{ citation.documentVersion }} · {{ citation.effectiveDate }}</span></div><h4>{{ citation.section }}</h4><p>{{ citation.summary }}</p></article><div v-if="!result.citations.length" class="inline-empty">没有可展示的可靠引用</div></div>
    </section>
  </AppShell>
</template>

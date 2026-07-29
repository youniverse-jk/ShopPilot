<script setup lang="ts">
import { onMounted, ref } from 'vue'
import AppShell from '../components/AppShell.vue'
import ApiFeedback from '../components/ApiFeedback.vue'
import { approvalApi, knowledgeApi } from '../api/services'
import type { UnknownRecord } from '../api/types'

const active = ref('approvals')
const approvals = ref<UnknownRecord[]>([])
const documents = ref<UnknownRecord[]>([])
const error = ref<unknown>(null)
const loading = ref(false)

const load = async () => {
  loading.value = true; error.value = null
  try {
    if (active.value === 'approvals') approvals.value = (await approvalApi.list({ status: 'PENDING', pageSize: 20 })).items
    else documents.value = (await knowledgeApi.documents({ pageSize: 20 })).items
  } catch (cause) { error.value = cause } finally { loading.value = false }
}
onMounted(load)
</script>

<template>
  <AppShell title="管理中心" description="审批与知识发布均需服务端角色授权，页面可见不代表拥有执行权限。">
    <section class="content-panel admin-panel">
      <el-tabs v-model="active" @tab-change="load"><el-tab-pane label="待审批任务" name="approvals" /><el-tab-pane label="知识文档" name="documents" /></el-tabs>
      <ApiFeedback v-if="error" :error="error" />
      <el-skeleton v-else-if="loading" :rows="7" animated />
      <el-table v-else-if="active === 'approvals'" :data="approvals" empty-text="暂无待审批任务">
        <el-table-column prop="approvalNo" label="审批号" min-width="180" /><el-table-column prop="riskLevel" label="风险等级" /><el-table-column prop="status" label="状态" /><el-table-column prop="createdAt" label="申请时间" min-width="170" />
      </el-table>
      <el-table v-else :data="documents" empty-text="暂无知识文档">
        <el-table-column prop="documentNo" label="文档号" min-width="180" /><el-table-column prop="title" label="标题" min-width="220" /><el-table-column prop="documentVersion" label="版本" /><el-table-column prop="status" label="状态" />
      </el-table>
    </section>
  </AppShell>
</template>

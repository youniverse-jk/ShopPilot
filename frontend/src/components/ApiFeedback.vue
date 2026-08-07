<script setup lang="ts">
import { computed } from 'vue'
import { ApiError } from '../api/http'

const props = defineProps<{ error: unknown; title?: string }>()

const detail = computed(() => {
  if (props.error instanceof ApiError) {
    if (props.error.code === 'FEATURE_NOT_IMPLEMENTED') {
      return { title: props.title ?? '接口已对接，业务能力待实现', text: 'Controller 已可访问，但对应后端业务仍处于 501 占位阶段。', type: 'warning' }
    }
    if (props.error.status === 401) return { title: '需要登录', text: '请登录后再访问当前用户的业务数据。', type: 'warning' }
    return { title: props.title ?? '请求未完成', text: `${props.error.message}（${props.error.code}）`, type: 'error' }
  }
  return { title: props.title ?? '请求未完成', text: '请稍后重试。', type: 'error' }
})
</script>

<template>
  <el-alert :title="detail.title" :description="detail.text" :type="detail.type" :closable="false" show-icon />
</template>

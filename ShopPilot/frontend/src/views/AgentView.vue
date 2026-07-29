<script setup lang="ts">
import { nextTick, ref } from 'vue'
import AppShell from '../components/AppShell.vue'
import ApiFeedback from '../components/ApiFeedback.vue'
import UiIcon from '../components/UiIcon.vue'
import { agentApi } from '../api/services'
import type { AgentMessage, AgentRun } from '../api/types'

const sessionId = ref('')
const content = ref('')
const messages = ref<AgentMessage[]>([])
const run = ref<AgentRun | null>(null)
const loading = ref(false)
const error = ref<unknown>(null)
const thread = ref<HTMLElement | null>(null)

const ensureSession = async () => {
  if (sessionId.value) return sessionId.value
  const session = await agentApi.createSession()
  sessionId.value = session.sessionId
  return session.sessionId
}

const send = async () => {
  if (!content.value.trim()) return
  loading.value = true; error.value = null
  const text = content.value.trim()
  try {
    const activeSession = await ensureSession()
    messages.value.push({ messageId: crypto.randomUUID(), role: 'USER', content: text, createdAt: new Date().toISOString() })
    content.value = ''
    const accepted = await agentApi.sendMessage(activeSession, text)
    run.value = await agentApi.run(accepted.runId)
    if (run.value.assistantMessage) messages.value.push(run.value.assistantMessage)
    await nextTick(); thread.value?.scrollTo({ top: thread.value.scrollHeight, behavior: 'smooth' })
  } catch (cause) { error.value = cause } finally { loading.value = false }
}
</script>

<template>
  <AppShell title="智能助手" description="模型负责理解与编排，真实业务操作由受控后端服务执行。">
    <div class="agent-workspace">
      <section class="content-panel chat-panel">
        <div class="panel-head"><div><h2>售后助手</h2><p>{{ sessionId ? `会话 ${sessionId}` : '新会话将在发送消息时创建' }}</p></div><span class="secure-label"><UiIcon name="shield" :size="15" />安全模式</span></div>
        <div ref="thread" class="chat-thread">
          <div v-if="!messages.length" class="agent-welcome"><span><UiIcon name="spark" :size="28" /></span><h2>告诉我你遇到的问题</h2><p>我可以查询订单和政策、查看物流，并在需要写操作时先生成预览让你确认。</p><div class="prompt-suggestions"><button @click="content = '帮我查看最近订单的物流进度'">查看最近订单物流</button><button @click="content = '耳机有杂音，我可以申请什么售后？'">咨询商品售后资格</button></div></div>
          <div v-for="message in messages" :key="message.messageId" class="message" :class="message.role.toLowerCase()"><span class="message-role">{{ message.role === 'USER' ? '你' : 'P' }}</span><div><p>{{ message.content }}</p><small>{{ new Date(message.createdAt).toLocaleTimeString('zh-CN', { hour: '2-digit', minute: '2-digit' }) }}</small></div></div>
          <div v-if="loading" class="message assistant"><span class="message-role">P</span><div class="thinking"><i /><i /><i /></div></div>
        </div>
        <ApiFeedback v-if="error" :error="error" />
        <div class="composer"><el-input v-model="content" type="textarea" :autosize="{ minRows: 2, maxRows: 5 }" maxlength="4000" placeholder="描述你的订单、物流或售后问题……" @keydown.ctrl.enter.prevent="send" /><div><span>Ctrl + Enter 发送</span><el-button type="primary" :loading="loading" :disabled="!content.trim()" @click="send">发送<UiIcon name="arrow" :size="16" /></el-button></div></div>
      </section>

      <aside class="content-panel run-panel">
        <div class="panel-head"><div><h2>执行轨迹</h2><p>只展示用户可理解的步骤摘要</p></div></div>
        <div v-if="!run" class="empty-block large"><UiIcon name="spark" :size="30" /><strong>等待任务开始</strong><span>发送消息后，这里会显示运行状态和待确认操作。</span></div>
        <template v-else>
          <div class="operation-state"><span class="state-dot" /><div><strong>{{ run.status }}</strong><span>{{ run.runId }}</span></div></div>
          <ol class="run-steps"><li v-for="(step, index) in run.steps" :key="index"><span>{{ index + 1 }}</span><div><strong>{{ step.title || step.type }}</strong><p>{{ step.summary || step.status }}</p></div></li></ol>
          <div v-if="run.pendingOperation" class="pending-operation"><div><UiIcon name="shield" /><strong>需要你的确认</strong></div><p>业务操作不会由对话文本直接执行，请检查预览后确认。</p><RouterLink class="primary-link" :to="`/after-sales?operationId=${run.pendingOperation.operationId}`">查看操作预览<UiIcon name="arrow" :size="16" /></RouterLink></div>
        </template>
      </aside>
    </div>
  </AppShell>
</template>
